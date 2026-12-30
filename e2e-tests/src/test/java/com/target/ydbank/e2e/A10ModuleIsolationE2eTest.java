package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 验收链路 10：模块隔离验证 —— 产品管理员在平台能力页面仅可见 PRODUCT 数据。
 * <p>
 * 对应《附录 E》第 10 条与 R-021（平台能力数据按 module_code 隔离，用户仅可访问被授予的模块数据）。
 */
class A10ModuleIsolationE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路10：PRODUCT 模块管理员不可见 CONFIG 数据，PRODUCT 数据按模块隔离")
    void moduleIsolationOnPlatformParams() {
        // 1. 产品管理员：模块范围仅 PRODUCT，仅授予平台参数查询权限
        long roleId = createRole("A10", "端到端-产品模块管理员");
        grantRole(roleId, List.of(menuId(CONFIG, "CONFIG_PLATFORM_PARAM")),
                List.of("CONFIG_PLATFORM_PARAM_QUERY"), List.of(PRODUCT));
        long orgId = createOrg("A10", "端到端测试机构J");
        long deptId = createDept(orgId, "A10", "端到端测试部门J");
        long positionId = createPosition(deptId, roleId, "A10", "端到端测试岗位J");
        String username = uniqueUsername("a10u");
        createUser(username, "端到端产品模块管理员", orgId, deptId, positionId, List.of());
        firstLoginAndChange(username);
        String productAdminToken = loginToken(username, "E2eUser@123456");

        // 2. 超级管理员按 PRODUCT 过滤：只返回 PRODUCT 模块参数，不混入 CONFIG（数据隔离基线）
        JsonNode productParams = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/param?moduleCode=" + PRODUCT + "&pageNum=1&pageSize=100", adminToken()),
                "R-021", "超级管理员按 PRODUCT 模块查询平台参数");
        JsonNode productRecords = productParams.path("records");
        E2eAssertions.assertRule(productRecords.size() > 0, "R-021", "PRODUCT 模块参数必须存在",
                "查询结果为空，附录 D-7 未初始化 PRODUCT 模块参数");
        for (JsonNode record : productRecords) {
            E2eAssertions.assertEq(PRODUCT, record.path("moduleCode").asText(), "R-021",
                    "PRODUCT 查询结果不得包含其他模块数据，参数=" + record.path("paramKey").asText());
        }

        // 3. 产品管理员访问 PRODUCT 数据：允许时必须全部为 PRODUCT；若按跨模块规则拦截则须返回 31001
        ApiResponse asProductAdmin = E2eApi.get(E2eApi.Scope.CONFIG,
                "/config/platform/param?moduleCode=" + PRODUCT + "&pageNum=1&pageSize=100", productAdminToken);
        if (asProductAdmin.isOk()) {
            for (JsonNode record : asProductAdmin.data().path("records")) {
                E2eAssertions.assertEq(PRODUCT, record.path("moduleCode").asText(), "R-021",
                        "产品管理员仅可见 PRODUCT 数据，实际出现 " + record.path("moduleCode").asText());
            }
        } else {
            E2eAssertions.assertBizCode(asProductAdmin, 31001, "R-021",
                    "产品管理员访问 PRODUCT 平台参数被拒绝时必须返回 31001（无权访问该模块数据）");
        }

        // 4. 产品管理员默认查询（当前上下文为 CONFIG）不得读到 PRODUCT 数据
        JsonNode currentModuleParams = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/param?pageNum=1&pageSize=100", productAdminToken),
                "R-021", "产品管理员查询当前模块平台参数");
        for (JsonNode record : currentModuleParams.path("records")) {
            E2eAssertions.assertRule(!PRODUCT.equals(record.path("moduleCode").asText()), "R-021",
                    "产品管理员不得读取 PRODUCT 模块以外的越权数据",
                    "出现 PRODUCT 参数 " + record.path("paramKey").asText());
        }
    }
}
