package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import com.target.ydbank.e2e.support.E2eConfig;
import com.target.ydbank.e2e.support.RedisCaptcha;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 端到端测试基座：环境自检、登录与组织/审批/产品夹具。
 * <p>
 * 测试数据隔离策略：所有业务编码均以 {@code E2E-<运行号>-} 前缀生成，运行号由启动时间与随机串组成，
 * 不修改附录 D 初始化数据；审计类数据按 R-040 只增不改，故不做删除。
 */
@Tag("e2e")
public abstract class E2eSupport {

    /** 产品模块编码 */
    protected static final String PRODUCT = "PRODUCT";

    /** 配置模块编码 */
    protected static final String CONFIG = "CONFIG";

    /** 申报审批业务类型（与 ProductConstants.BIZ_TYPE_DECLARE 一致） */
    protected static final String BIZ_DECLARE = "PRODUCT_DECLARE";

    /** 发行审批业务类型（与 ProductConstants.BIZ_TYPE_ISSUE 一致） */
    protected static final String BIZ_ISSUE = "PRODUCT_ISSUE";

    /** 变更审批业务类型（与 ProductConstants.BIZ_TYPE_CHANGE 一致） */
    protected static final String BIZ_CHANGE = "PRODUCT_CHANGE";

    /** 第一阶段活期存款产品类型 ID（附录 D-8 初始化数据） */
    protected static final long PROD_TYPE_CURRENT_DEPOSIT = 7101L;

    /** 审批节点代理人样例用户（V4 内置系统管理员 2402，与审批人 2401 不同） */
    protected static final long DELEGATE_USER_ID = 2402L;

    /** 运行号：同一 JVM 内所有用例共享，保证编码唯一且可追溯 */
    private static final String RUN_ID = buildRunId();

    private static String cachedAdminToken;

    private static Long cachedAdminUserId;

    protected final String runId = RUN_ID;

    /**
     * 环境自检：网关与必要中间件不可用时跳过（报告中记录为 skipped 并给出配置指引）。
     */
    @BeforeEach
    void preflight() {
        ApiResponse probe;
        try {
            probe = E2eApi.get(E2eApi.Scope.GATEWAY, "/iam/captcha", null);
        } catch (IllegalStateException ex) {
            Assumptions.abort("端到端环境不可用：无法连接 " + E2eConfig.GATEWAY_URL
                    + "（" + ex.getMessage() + "）。请先启动 gateway/iam/config/product 服务，"
                    + "或通过 -De2e.gatewayUrl / -De2e.mode=direct 指向可用环境");
            return;
        }
        Assumptions.assumeTrue(probe.httpStatus() == 200 && probe.code() == 200,
                "端到端环境不可用：GET " + E2eConfig.GATEWAY_URL + "/iam/captcha 未返回成功（"
                        + probe.describe() + "）。请先启动 gateway/iam/config/product 服务，"
                        + "或通过 -De2e.gatewayUrl / -De2e.mode=direct 指向可用环境");
        Assumptions.assumeTrue(RedisCaptcha.available(),
                "端到端环境缺少 Redis：" + E2eConfig.REDIS_HOST + ":" + E2eConfig.REDIS_PORT
                        + "。非超级管理员登录必须校验图形验证码（R-006），用例需从 Redis 读取验证码原文");
    }

    // ==================== 登录与口令 ====================

    /**
     * 登录并返回 LoginVO 数据节点；非超级管理员自动携带图形验证码（R-006）。
     */
    protected JsonNode login(String username, String password) {
        return E2eAssertions.assertOk(loginRaw(username, password), "《安全与认证》7.1", "用户登录：" + username);
    }

    /**
     * 原始登录调用：不做成功断言，供「账号停用 / 口令错误」等反向断言使用。
     */
    protected ApiResponse loginRaw(String username, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", password);
        body.put("deviceType", "WEB");
        if (!E2eConfig.ADMIN_USERNAME.equals(username)) {
            ApiResponse captchaResponse = E2eApi.get(E2eApi.Scope.IAM, "/iam/captcha", null);
            JsonNode captchaData = E2eAssertions.assertOk(captchaResponse, "《安全与认证》7.1", "获取图形验证码");
            String captchaKey = E2eAssertions.requireField(captchaData, "captchaKey", "《安全与认证》7.1",
                    "获取图形验证码").asText();
            body.put("captchaKey", captchaKey);
            body.put("captchaCode", RedisCaptcha.code(captchaKey));
        }
        return E2eApi.post(E2eApi.Scope.IAM, "/iam/login", body, null, null);
    }

    /**
     * 超级管理员登录：内置账号免验证码，首登时自动完成强制改密（R-006）。
     */
    protected synchronized String adminToken() {
        if (cachedAdminToken != null) {
            return cachedAdminToken;
        }
        ApiResponse response = E2eApi.post(E2eApi.Scope.IAM, "/iam/login",
                Map.of("username", E2eConfig.ADMIN_USERNAME, "password", E2eConfig.ADMIN_PASSWORD,
                        "deviceType", "WEB"), null, null);
        if (!response.isOk()) {
            response = E2eApi.post(E2eApi.Scope.IAM, "/iam/login",
                    Map.of("username", E2eConfig.ADMIN_USERNAME, "password", E2eConfig.INITIAL_PASSWORD,
                            "deviceType", "WEB"), null, null);
        }
        JsonNode data = E2eAssertions.assertOk(response, "附录 D-4 / R-006",
                "超级管理员登录（口令取 E2E_ADMIN_PASSWORD 或初始口令）");
        if (data.path("firstLogin").asBoolean(false)) {
            String restrictedToken = E2eAssertions.requireField(data, "accessToken", "R-006",
                    "首登返回受限令牌").asText();
            changePassword(restrictedToken, E2eConfig.ADMIN_USERNAME, E2eConfig.INITIAL_PASSWORD,
                    E2eConfig.ADMIN_PASSWORD);
            data = E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.IAM, "/iam/login",
                            Map.of("username", E2eConfig.ADMIN_USERNAME, "password", E2eConfig.ADMIN_PASSWORD,
                                    "deviceType", "WEB"), null, null),
                    "R-006", "超级管理员完成首登改密后重新登录");
        }
        cachedAdminToken = E2eAssertions.requireField(data, "accessToken", "《安全与认证》7.3",
                "登录返回 accessToken").asText();
        cachedAdminUserId = data.path("user").path("userId").asLong();
        return cachedAdminToken;
    }

    /**
     * 超级管理员 userId：审批节点指定人、附加角色等夹具需要。
     */
    protected long adminUserId() {
        adminToken();
        return cachedAdminUserId == null ? 0L : cachedAdminUserId;
    }

    /**
     * 用指定用户名口令登录并返回 accessToken（非超级管理员自动带验证码）。
     */
    protected String loginToken(String username, String password) {
        return E2eAssertions.requireField(login(username, password), "accessToken", "《安全与认证》7.3",
                "登录返回 accessToken：" + username).asText();
    }

    /**
     * 首登强制改密（R-006）：成功后清除首登标志。
     */
    protected void changePassword(String token, String username, String oldPassword, String newPassword) {
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.IAM, "/iam/change-password",
                        Map.of("username", username, "oldPassword", oldPassword, "newPassword", newPassword,
                                "confirmPassword", newPassword), token, E2eApi.idem(runId, "changePwd", username)),
                "R-006", "首次登录强制改密：" + username);
    }

    /**
     * 新建用户完成首登改密并返回可用令牌。
     */
    protected String firstLoginAndChange(String username) {
        JsonNode firstLogin = login(username, E2eConfig.INITIAL_PASSWORD);
        E2eAssertions.assertEq(true, firstLogin.path("firstLogin").asBoolean(false), "R-006",
                "新用户首次登录必须返回 firstLogin=true");
        E2eAssertions.assertEq(true, firstLogin.path("restricted").asBoolean(false), "R-006",
                "首登必须返回受限令牌");
        String restricted = E2eAssertions.requireField(firstLogin, "accessToken", "R-006", "首登受限令牌").asText();
        changePassword(restricted, username, E2eConfig.INITIAL_PASSWORD, E2eConfig.CHANGED_PASSWORD);
        return E2eAssertions.requireField(login(username, E2eConfig.CHANGED_PASSWORD), "accessToken", "R-006",
                "改密后重新登录令牌").asText();
    }

    // ==================== 组织与授权夹具 ====================

    protected long createOrg(String suffix, String orgName) {
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/org",
                        Map.of("orgCode", unique("ORG", suffix), "orgName", orgName, "orgType", "INTERNAL"),
                        adminToken(), E2eApi.idem(runId, "org", suffix)),
                "R-001", "新增机构：" + orgName).asLong();
    }

    protected long createDept(long orgId, String suffix, String deptName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("deptCode", unique("DEPT", suffix));
        body.put("deptName", deptName);
        body.put("orgId", orgId);
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/org/dept", body, adminToken(),
                        E2eApi.idem(runId, "dept", suffix)), "R-002", "新增部门：" + deptName).asLong();
    }

    protected long createRole(String suffix, String roleName) {
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/org/role",
                        Map.of("roleCode", unique("ROLE", suffix), "roleName", roleName), adminToken(),
                        E2eApi.idem(runId, "role", suffix)), "《组织结构》8.4", "新增角色：" + roleName).asLong();
    }

    protected long createPosition(long deptId, long roleId, String suffix, String positionName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("positionCode", unique("POS", suffix));
        body.put("positionName", positionName);
        body.put("deptId", deptId);
        body.put("roleId", roleId);
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/org/position", body, adminToken(),
                        E2eApi.idem(runId, "pos", suffix)), "《组织结构》8.3", "新增岗位：" + positionName).asLong();
    }

    protected void grantRole(long roleId, List<Long> menuIds, List<String> permissionCodes, List<String> moduleCodes) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("menuIds", menuIds);
        body.put("permissionCodes", permissionCodes);
        body.put("moduleCodes", moduleCodes);
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.CONFIG, "/config/org/role/" + roleId + "/grant", body,
                        adminToken(), E2eApi.idem(runId, "grant", roleId, permissionCodes.hashCode())),
                "《组织结构》8.4 / R-009", "角色授权：roleId=" + roleId);
    }

    protected long createUser(String username, String realName, long orgId, long deptId, long positionId,
                              List<Long> extraRoleIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("realName", realName);
        body.put("orgId", orgId);
        body.put("deptId", deptId);
        body.put("positionId", positionId);
        body.put("approvalEnabled", 1);
        if (extraRoleIds != null && !extraRoleIds.isEmpty()) {
            body.put("extraRoleIds", extraRoleIds);
        }
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/org/user", body, adminToken(),
                        E2eApi.idem(runId, "user", username)), "R-005", "新增用户：" + username).asLong();
    }

    /**
     * 按模块与菜单编码查询菜单 ID：授权页面可见（R-010 页面勾选即授予所需权限码）。
     */
    protected long menuId(String moduleCode, String menuCode) {
        JsonNode tree = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/menu/tree?moduleCode=" + moduleCode, adminToken()),
                "《菜单与权限》9.1", "按模块查询菜单树：" + moduleCode);
        Long id = findMenuId(tree, menuCode);
        E2eAssertions.assertRule(id != null, "《菜单与权限》9.1", "查询菜单：" + menuCode,
                "初始化菜单树缺少 " + menuCode + "，附录 D-5 未完整初始化");
        return id;
    }

    private Long findMenuId(JsonNode nodes, String menuCode) {
        if (nodes == null || !nodes.isArray()) {
            return null;
        }
        for (JsonNode node : nodes) {
            if (menuCode.equals(node.path("menuCode").asText())) {
                return node.path("id").asLong();
            }
            Long child = findMenuId(node.path("children"), menuCode);
            if (child != null) {
                return child;
            }
        }
        return null;
    }

    // ==================== 审批流夹具 ====================

    /**
     * 新建并启用三级审批模板：初审 → 复审 → 终审（R-014 固定三节点）。
     *
     * @param bizType     业务类型
     * @param approverIds 三个节点的指定审批人（按顺序）
     * @param moduleCode  期望归属模块，用于断言模板模块归属（R-021）
     */
    protected long createEnabledFlow(String suffix, String flowName, String bizType, List<Long> approverIds,
                                     String moduleCode) {
        long flowId = E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG, "/config/platform/approval/flow",
                        Map.of("flowName", flowName, "bizType", bizType, "titleSuffix", "E2E",
                                "moduleCode", moduleCode),
                        adminToken(), E2eApi.idem(runId, "flow", suffix)),
                "《平台能力》10.1", "新增审批流模板：" + flowName).asLong();
        List<Map<String, Object>> nodes = new ArrayList<>();
        String[] names = {"初审", "复审", "终审"};
        for (int i = 0; i < names.length; i++) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("nodeName", names[i]);
            node.put("resolverType", "SPECIFIED");
            node.put("approverId", approverIds.get(i));
            node.put("delegateUserId", DELEGATE_USER_ID);
            node.put("backStrategy", i == 0 ? "TERMINATE" : "PREV_NODE");
            node.put("opinionRequired", i == 0 ? 0 : 1);
            node.put("timeoutStrategy", "REMIND_BACK");
            node.put("timeoutWorkdays", 1);
            nodes.add(node);
        }
        Map<String, Object> nodesBody = new LinkedHashMap<>();
        nodesBody.put("moduleCode", moduleCode);
        nodesBody.put("nodes", nodes);
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/flow/" + flowId + "/nodes", nodesBody,
                        adminToken(), E2eApi.idem(runId, "flowNodes", flowId)),
                "R-014", "编排审批节点：初审→复审→终审");
        JsonNode detail = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/flow/" + flowId + "?moduleCode=" + moduleCode, adminToken()),
                "《平台能力》10.1", "查询审批流详情");
        E2eAssertions.assertEq(moduleCode, detail.path("moduleCode").asText(), "R-021",
                "审批流模板归属模块必须为 " + moduleCode + "（产品申报/发行/变更流由产品中心使用）");
        ApiResponse enabled = E2eApi.post(E2eApi.Scope.CONFIG,
                "/config/platform/approval/flow/" + flowId + "/enable?moduleCode=" + moduleCode, null, adminToken(),
                E2eApi.idem(runId, "flowEnable", flowId));
        if (enabled.code() != 200 && enabled.code() != 31021) {
            E2eAssertions.assertOk(enabled, "R-015", "启用审批流模板");
        }
        return flowId;
    }

    // ==================== 产品夹具 ====================

    /**
     * 新增产品草稿：仅填写主表必填项，其余申报要素在续写时补齐（11.4 草稿可反复保存）。
     */
    protected long createDraft(String prodCode, String prodName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("prodTypeId", PROD_TYPE_CURRENT_DEPOSIT);
        body.put("prodCode", prodCode);
        body.put("prodName", prodName);
        body.put("currency", "CNY");
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT, "/product/ledger/draft", body,
                        adminToken(), E2eApi.idem(runId, "draft", prodCode)),
                "《产品中心》11.4", "新建产品草稿：" + prodCode).asLong();
    }

    /**
     * 完整申报要素：满足字段定义必填清单（附录 D-8 版本 1）。
     */
    protected List<Map<String, Object>> completeDeclareFields(String prodCode, String prodName) {
        LocalDate start = LocalDate.now().minusDays(1);
        LocalDate end = LocalDate.now().plusDays(30);
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("prodName", prodName));
        fields.add(field("prodCode", prodCode));
        fields.add(field("prodTypeCode", "CURRENT_DEPOSIT"));
        fields.add(field("catalogId", "0"));
        fields.add(field("currency", "CNY"));
        fields.add(field("minAmount", "10000.00"));
        fields.add(field("termValue", "12"));
        fields.add(field("termUnit", "MONTH"));
        fields.add(field("rateScheme", "FIXED"));
        fields.add(field("execRate", "2.10000000"));
        fields.add(field("interestMethod", "SIMPLE"));
        fields.add(field("settleMethod", "QUARTERLY"));
        fields.add(field("saleStartDate", start.toString()));
        fields.add(field("saleEndDate", end.toString()));
        fields.add(field("prodIntro", "端到端测试产品"));
        return fields;
    }

    /**
     * 续写草稿：补齐申报要素，返回乐观锁版本号（R-023 草稿态可修改）。
     */
    protected void updateDraft(long productId, String prodCode, String prodName, Integer version) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("prodCode", prodCode);
        body.put("prodName", prodName);
        body.put("currency", "CNY");
        if (version != null && version >= 0) {
            body.put("version", version);
        }
        body.put("fields", completeDeclareFields(prodCode, prodName));
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.PRODUCT, "/product/ledger/" + productId + "/draft", body,
                        adminToken(), E2eApi.idem(runId, "draftUpdate", productId)),
                "R-023 / 《产品中心》11.4", "续写产品草稿：productId=" + productId);
    }

    /**
     * 构造「申报已通过」产品：配置申报流 → 草稿 → 续写 → 提交申报 → 三级审批通过 → 状态同步。
     */
    protected long declareApprovedProduct(String suffix, String prodName) {
        createEnabledFlow(suffix + "DF", "端到端-申报审批流-" + suffix, BIZ_DECLARE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);
        String prodCode = unique("PRD", suffix);
        long productId = createDraft(prodCode, prodName);
        updateDraft(productId, prodCode, prodName, -1);
        JsonNode submitted = submitDeclare(productId);
        long instanceId = E2eAssertions.requireField(submitted, "instanceId", "《产品中心》11.4",
                "提交申报必须返回审批实例").asLong();
        approveAllLevels(instanceId, PRODUCT);
        String status = productStatus(productId);
        E2eAssertions.assertEq("DECLARE_APPROVED", status, "附录 B.1 / 《产品中心》11.4",
                "申报审批通过后产品状态必须为申报通过（DECLARE_APPROVED），当前=" + status
                        + "；若为 PENDING_APPROVAL 说明 PRODUCT 模块无可用申报审批模板（R-017/10.1）");
        return productId;
    }

    protected JsonNode submitDeclare(long productId) {
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT,
                        "/product/ledger/" + productId + "/submit", null, adminToken(),
                        E2eApi.idem(runId, "declareSubmit", productId)),
                "《产品中心》11.4", "提交申报审批：productId=" + productId);
    }

    protected JsonNode productDetail(long productId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT, "/product/ledger/" + productId,
                adminToken()), "《产品中心》11.3", "查询产品详情：productId=" + productId);
    }

    /**
     * 查询产品当前状态；详情查询会触发审批状态同步（见 ProductApprovalSynchronizer）。
     */
    protected String productStatus(long productId) {
        return productDetail(productId).path("product").path("prodStatus").asText();
    }

    protected JsonNode productFiles(long productId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/file?productId=" + productId + "&pageNum=1&pageSize=50", adminToken()),
                "《产品中心》11.7", "查询产品文件：productId=" + productId);
    }

    // ==================== 审批任务夹具 ====================

    protected JsonNode pendingTasks(String moduleCode) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task?moduleCode=" + moduleCode + "&status=PENDING&pageNum=1&pageSize=50",
                        adminToken()), "《平台能力》10.2", "查询待审批任务：" + moduleCode);
    }

    /**
     * 按实例取当前待办任务 ID；无待办返回 null。
     */
    protected Long pendingTaskId(long instanceId, String moduleCode) {
        JsonNode records = pendingTasks(moduleCode).path("records");
        for (JsonNode record : records) {
            if (record.path("instanceId").asLong() == instanceId) {
                return record.path("id").asLong();
            }
        }
        return null;
    }

    protected void approve(long taskId, String opinion) {
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task/" + taskId + "/approve", Map.of("opinion", opinion),
                        adminToken(), E2eApi.idem(runId, "approve", taskId)),
                "R-034 / 《平台能力》10.2", "审批通过：taskId=" + taskId);
    }

    protected void reject(long taskId, String opinion) {
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task/" + taskId + "/reject", Map.of("opinion", opinion),
                        adminToken(), E2eApi.idem(runId, "reject", taskId)),
                "《平台能力》10.2", "审批拒绝：taskId=" + taskId);
    }

    protected void returnBack(long taskId, String opinion) {
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task/" + taskId + "/return", Map.of("opinion", opinion),
                        adminToken(), E2eApi.idem(runId, "return", taskId)),
                "《平台能力》10.2", "审批退回：taskId=" + taskId);
    }

    protected JsonNode instanceDetail(long instanceId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task/instances/" + instanceId, adminToken()),
                "《平台能力》10.3", "查询审批实例详情：instanceId=" + instanceId);
    }

    protected JsonNode instanceHistory(long instanceId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/task/instances/" + instanceId + "/history", adminToken()),
                "《平台能力》10.3", "查询审批历史：instanceId=" + instanceId);
    }

    /**
     * 依次通过三级审批，直到实例状态不再为审批中（APPROVING）。
     */
    protected void approveAllLevels(long instanceId, String moduleCode) {
        for (int level = 1; level <= 3; level++) {
            String status = instanceDetail(instanceId).path("status").asText();
            if (!"APPROVING".equals(status)) {
                return;
            }
            Long taskId = pendingTaskId(instanceId, moduleCode);
            E2eAssertions.assertRule(taskId != null, "《平台能力》10.2", "第 " + level + " 级审批",
                    "实例 " + instanceId + " 处于审批中但当前用户无待办任务");
            approve(taskId, "同意（第 " + level + " 级）");
        }
    }

    // ==================== 发行、上下架、变更夹具 ====================

    protected JsonNode saveIssue(long productId, int version) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (version >= 0) {
            body.put("version", version);
        }
        // 覆盖字段定义要求的全部发行必填项，保证完整性校验通过（R-025、R-026）
        body.put("fields", List.of(
                field("issueStartDate", LocalDate.now().toString()),
                field("issueEndDate", LocalDate.now().plusDays(30).toString()),
                field("valueDate", LocalDate.now().plusDays(1).toString()),
                field("maturityDate", LocalDate.now().plusMonths(12).toString()),
                field("interestStartDate", LocalDate.now().plusDays(1).toString()),
                field("issueTerm", "365"),
                field("raiseMethod", "DIRECT"),
                field("raiseLimit", "100000000.00"),
                field("raiseFailDeal", "REFUND"),
                field("minSubscribeAmount", "1000.00"),
                field("issueRateType", "FIXED"),
                field("issueExecRate", "0.0350"),
                field("feeChargeMethod", "UPFRONT"),
                field("interestBase", "ACT_365"),
                field("dayCountRule", "HEAD_EXCLUDED"),
                field("issueSettleMethod", "ON_MATURITY"),
                field("settleCycle", "QUARTERLY"),
                field("settleDate", "21"),
                field("interestPostingMethod", "AUTO"),
                field("purchaseMin", "1000.00"),
                field("redeemRule", "支持部分赎回，提前支取按活期利率计息"),
                field("arrivalTime", "T_PLUS_1"),
                field("openDayRule", "DAILY"),
                field("customerLimit", "5000000.00"),
                field("customerAccessType", "ALL"),
                field("issueSaleChannel", "COUNTER"),
                field("issueOrg", "云盾银行总行"),
                field("issueRiskLevel", "R1"),
                field("riskDiscloseMode", "WRITTEN"),
                field("infoDisclosure", "WEBSITE"),
                field("accountingOrg", "运营管理部"),
                field("clearingMode", "IN_HOUSE"),
                field("issueMaturityHandle", "AUTO_REDEEM"),
                field("perfBenchmark", "以实际结息利率为准"),
                field("productManager", "张伟"),
                field("contactPerson", "李娜"),
                field("contactPhone", "01088886666")));
        return E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.PRODUCT, "/product/issue/" + productId, body,
                        adminToken(), E2eApi.idem(runId, "issueSave", productId, version)),
                "《产品中心》11.5 / R-025", "保存发行信息：productId=" + productId);
    }

    protected JsonNode completeness(long productId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/issue/" + productId + "/completeness", adminToken()),
                "R-025", "发行信息完整性校验：productId=" + productId);
    }

    protected JsonNode generateAllAttachments(long productId) {
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT,
                        "/product/issue/" + productId + "/attachments/generate-all", null, adminToken(),
                        E2eApi.idem(runId, "genAll", productId)),
                "R-026 / R-028", "一键生成全部附件：productId=" + productId);
    }

    /**
     * 轮询生成批次直到终态（SUCCESS/PARTIAL/FAILED），返回批次详情。
     */
    protected JsonNode awaitBatch(long productId, long batchId) {
        long deadline = System.currentTimeMillis() + E2eConfig.BATCH_TIMEOUT_MS;
        JsonNode batch = null;
        while (System.currentTimeMillis() < deadline) {
            batch = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                            "/product/issue/" + productId + "/batches/" + batchId, adminToken()),
                    "R-028", "轮询附件生成批次：batchId=" + batchId);
            String status = batch.path("status").asText();
            if ("SUCCESS".equals(status) || "PARTIAL".equals(status) || "FAILED".equals(status)) {
                return batch;
            }
            sleep(Duration.ofMillis(500));
        }
        E2eAssertions.assertRule(false, "R-028", "附件生成异步批次",
                "批次 " + batchId + " 在 " + E2eConfig.BATCH_TIMEOUT_MS + "ms 内未进入终态，最后状态="
                        + (batch == null ? "null" : batch.path("status").asText()));
        return batch;
    }

    protected JsonNode submitIssue(long productId) {
        return E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT,
                        "/product/issue/" + productId + "/submit", null, adminToken(),
                        E2eApi.idem(runId, "issueSubmit", productId)),
                "《产品中心》11.5", "提交发行审批：productId=" + productId);
    }

    protected void configureChannel(long productId, String channelCode) {
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.PRODUCT, "/product/shelf/" + productId + "/channels",
                        List.of(Map.of("channelCode", channelCode, "channelName", "端到端测试渠道")), adminToken(),
                        E2eApi.idem(runId, "channel", productId, channelCode)),
                "《产品中心》11.8", "配置销售渠道：" + channelCode);
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT,
                        "/product/shelf/" + productId + "/channels/publish",
                        Map.of("channelCodes", List.of(channelCode)), adminToken(),
                        E2eApi.idem(runId, "publish", productId, channelCode)),
                "《产品中心》11.8", "渠道发布：" + channelCode);
    }

    protected void saveSaleOrg(long productId, String orgCode) {
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.PRODUCT, "/product/shelf/" + productId + "/sale-orgs",
                        List.of(Map.of("orgCode", orgCode, "orgName", "云盾银行总行", "sortNo", 10)), adminToken(),
                        E2eApi.idem(runId, "saleOrg", productId, orgCode)),
                "《产品中心》11.8", "配置可售机构：" + orgCode);
    }

    protected JsonNode shelfStatus(long productId) {
        return E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/shelf/" + productId + "/status", adminToken()),
                "《产品中心》11.8", "查询上下架状态：productId=" + productId);
    }

    protected void shelf(long productId) {
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT, "/product/shelf/" + productId + "/shelf", null,
                        adminToken(), E2eApi.idem(runId, "shelf", productId)),
                "R-033", "产品上架：productId=" + productId);
    }

    /**
     * 构造「发行已通过」产品：申报通过 → 发行补充 → 完整性校验 → 异步生成附件 → 发行审批三级通过。
     */
    protected long issueApprovedProduct(String suffix, String prodName) {
        createEnabledFlow(suffix + "IF", "端到端-发行审批流-" + suffix, BIZ_ISSUE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);
        long productId = declareApprovedProduct(suffix, prodName);
        saveIssue(productId, -1);
        JsonNode complete = completeness(productId);
        E2eAssertions.assertEq(true, complete.path("complete").asBoolean(false), "R-025",
                "发行补充后完整性校验必须通过，未完成项=" + complete.path("items"));
        JsonNode batch = generateAllAttachments(productId);
        JsonNode finished = awaitBatch(productId, batch.path("id").asLong());
        E2eAssertions.assertRule(!"FAILED".equals(finished.path("status").asText()), "R-028",
                "必需附件异步生成不得全部失败",
                "批次状态=" + finished.path("status").asText() + "，明细=" + finished.path("details")
                        + "；请按《产品中心》11.6 配置可生成文档模板并绑定取数脚本");
        JsonNode submitted = submitIssue(productId);
        long instanceId = E2eAssertions.requireField(submitted, "instanceId", "《产品中心》11.5",
                "提交发行审批必须返回审批实例").asLong();
        approveAllLevels(instanceId, PRODUCT);
        String status = productStatus(productId);
        E2eAssertions.assertEq("ISSUE_APPROVED", status, "附录 B.1", "发行审批通过后产品状态必须为发行通过，当前=" + status);
        return productId;
    }

    // ==================== 工具 ====================

    protected static Map<String, Object> field(String fieldCode, String fieldValue) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("fieldCode", fieldCode);
        map.put("fieldValue", fieldValue);
        return map;
    }

    /**
     * 唯一编码：E2E-运行号-后缀，长度不超过 64。
     */
    protected String unique(String kind, String suffix) {
        return ("E2E" + runId.substring(8) + kind + suffix).toUpperCase();
    }

    protected String uniqueUsername(String suffix) {
        return ("e2e" + runId.substring(8) + suffix).toLowerCase();
    }

    protected static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static String buildRunId() {
        return java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .format(java.time.LocalDateTime.now())
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}
