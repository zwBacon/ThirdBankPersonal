package com.target.ydbank.iam.core;

/**
 * 全局错误码，区段划分见《全局规约》6.2。
 *
 * <pre>
 * 10000–19999 通用与参数校验
 * 20000–29999 认证与会话
 * 21000–21999 网关与权限
 * 30000–39999 组织权限
 * 31000–39999 平台能力
 * 40000–49999 产品中心
 * 50000–59999 存款中心
 * 60000–69999 营销中心
 * 70000–79999 监管报送
 * 80000–89999 批量调度
 * </pre>
 */
public enum ErrorCode {

    /** 成功 */
    SUCCESS(200, "success"),

    // ==================== 10000–19999 通用与参数校验 ====================
    PARAM_INVALID(10000, "参数校验失败"),
    PARAM_MISSING(10001, "必填参数缺失"),
    PARAM_TYPE_MISMATCH(10002, "参数类型不匹配"),
    REQUEST_BODY_INVALID(10003, "请求体格式错误"),
    IDEMPOTENT_CONFLICT(10004, "请求重复提交"),
    OPTIMISTIC_LOCK_CONFLICT(10005, "数据已被他人修改，请刷新后重试"),
    DATA_NOT_FOUND(10006, "数据不存在"),
    OPERATION_FAILED(10007, "操作失败"),
    SYSTEM_ERROR(10999, "系统内部错误"),

    // ==================== 20000–29999 认证与会话 ====================
    UNAUTHENTICATED(20000, "未认证"),
    TOKEN_INVALID(20001, "令牌无效"),
    TOKEN_EXPIRED(20002, "令牌已过期"),
    SESSION_EXPIRED(20003, "会话已过期"),
    PASSWORD_INCORRECT(20004, "用户名或密码错误"),
    ACCOUNT_LOCKED(20005, "账号已锁定"),
    ACCOUNT_DISABLED(20006, "账号已停用"),
    CAPTCHA_INVALID(20007, "图形验证码错误或已失效"),
    PASSWORD_POLICY_VIOLATION(20008, "密码不符合安全策略：须为 8-20 位，包含大写字母、小写字母、数字、符号，且不得与用户名相同"),
    PASSWORD_CONFIRM_MISMATCH(20009, "两次输入的新密码不一致"),
    FIRST_LOGIN_REQUIRED(20010, "首次登录须先修改密码"),
    REFRESH_TOKEN_INVALID(20011, "刷新令牌无效或已失效"),

    // ==================== 21000–21999 网关与权限 ====================
    FORBIDDEN(21000, "越权访问"),
    NO_PERMISSION(21001, "无操作权限"),
    API_NOT_FOUND(21002, "接口不存在"),
    API_DISABLED(21003, "接口已停用"),
    RATE_LIMITED(21004, "请求过于频繁"),

    // ==================== 30000–30999 组织权限 ====================
    ORG_NOT_FOUND(30000, "机构不存在"),
    DEPT_NOT_FOUND(30001, "部门不存在"),
    POSITION_NOT_FOUND(30002, "岗位不存在"),
    ROLE_NOT_FOUND(30003, "角色不存在"),
    USER_NOT_FOUND(30004, "用户不存在"),
    MENU_NOT_FOUND(30005, "菜单不存在"),
    GRANT_DENIED(30006, "授权范围非法"),
    ORG_CODE_DUPLICATED(30007, "机构代码已存在"),
    ORG_REFERENCED(30008, "机构已被引用，不可删除，仅可停用"),
    ORG_SUB_NOT_DISABLED(30009, "机构下部门或岗位未全部停用，不可停用"),
    ORG_PARENT_INVALID(30010, "上级机构不合法"),
    DEPT_CODE_DUPLICATED(30011, "部门编码已存在"),
    DEPT_NAME_DUPLICATED(30012, "同一机构下部门名称已存在"),
    DEPT_ORG_NOT_INTERNAL(30013, "仅内部机构可建立部门"),
    DEPT_REFERENCED(30014, "部门已被岗位或用户引用，不可删除，仅可停用"),
    POSITION_CODE_DUPLICATED(30015, "岗位编码已存在"),
    POSITION_NAME_DUPLICATED(30016, "同一部门下岗位名称已存在"),
    POSITION_REFERENCED(30017, "岗位已被用户引用，不可删除，仅可停用"),
    ROLE_CODE_DUPLICATED(30018, "角色编码已存在"),
    ROLE_SUPER_ADMIN_PROTECTED(30019, "超级管理员角色不可编辑、不可停用、不可删除"),
    ROLE_REFERENCED(30020, "角色已被岗位或用户引用，不可删除，仅可停用"),
    PERMISSION_NOT_FOUND(30021, "权限资源不存在"),
    MODULE_NOT_FOUND(30022, "模块不存在"),
    USER_HANDOVER_PENDING(30023, "用户存在在途审批任务，须完成离岗交接后方可停用"),
    USERNAME_DUPLICATED(30024, "用户名已存在"),
    USER_ORG_DEPT_POSITION_MISMATCH(30025, "机构、部门与岗位不匹配"),
    MENU_CODE_DUPLICATED(30026, "菜单编码已存在"),
    MENU_REFERENCED(30027, "菜单已被角色或权限资源引用，请先解除引用"),
    MENU_MODULE_IMMUTABLE(30028, "菜单归属模块固定，禁止跨模块迁移"),
    MENU_PARENT_INVALID(30029, "上级菜单不合法"),
    MENU_HAS_CHILDREN(30030, "存在下级菜单，不可删除"),

    // ==================== 31000–39999 平台能力 ====================
    MODULE_CONTEXT_MISSING(31000, "模块上下文缺失"),
    MODULE_ACCESS_DENIED(31001, "无权访问该模块数据"),
    APPROVAL_INSTANCE_NOT_FOUND(31002, "审批实例不存在"),
    APPROVAL_STATE_CONFLICT(31003, "审批状态冲突"),
    FILE_NOT_FOUND(31004, "文件不存在"),
    DICT_NOT_FOUND(31005, "字典项不存在"),
    PARAM_NOT_FOUND(31006, "参数不存在"),
    WORK_DATE_NOT_FOUND(31007, "工作日未配置"),
    DICT_TYPE_DUPLICATED(31008, "字典类型编码已存在"),
    DICT_ITEM_DUPLICATED(31009, "同一字典下字典项编码已存在"),
    DICT_GLOBAL_READONLY(31010, "全局字典由平台维护，业务模块只读"),
    PARAM_READONLY(31011, "参数不可修改"),
    PARAM_VALUE_INVALID(31012, "参数值不合法"),
    WORK_DATE_DUPLICATED(31013, "该日期已存在日历配置"),
    FILE_TOO_LARGE(31014, "文件大小超过上限"),
    FILE_REFERENCED(31015, "文件已被业务引用，不可删除"),
    FILE_PREVIEW_DISABLED(31016, "在线预览未开启，仅可下载"),
    FILE_STORAGE_ERROR(31017, "文件存储操作失败"),
    FLOW_NOT_FOUND(31018, "审批流模板不存在"),
    NODE_NOT_FOUND(31019, "审批节点不存在"),
    TASK_NOT_FOUND(31020, "审批任务不存在"),
    FLOW_ALREADY_ENABLED(31021, "同一模块同一业务类型已存在启用中的审批模板"),
    NODE_ORDER_INVALID(31022, "审批节点顺序或名称不符合约束"),
    DELEGATE_CYCLE(31023, "审批委托形成环，不允许委托"),
    APPROVER_UNRESOLVED(31024, "节点审批人无法解析，请检查岗位在岗人员或指定审批人"),
    TASK_NOT_ASSIGNED(31025, "非当前任务的审批人或有效被委托人，无权处理"),
    DELEGATE_NOT_FOUND(31026, "审批委托不存在"),
    OPINION_REQUIRED(31027, "该节点审批意见必填"),

    // ==================== 40000–49999 产品中心 ====================
    PRODUCT_NOT_FOUND(40000, "产品不存在"),
    PRODUCT_STATE_CONFLICT(40001, "产品状态冲突"),
    PRODUCT_CODE_DUPLICATED(40002, "产品编码已存在"),
    PRODUCT_TYPE_NOT_FOUND(40003, "产品类型不存在"),
    PRODUCT_TYPE_CODE_DUPLICATED(40004, "产品类型编码已存在"),
    PRODUCT_TYPE_FINANCE_DISABLED(40005, "理财类产品类型结构保留，第一阶段暂不启用"),
    FIELD_DEF_NOT_FOUND(40006, "字段定义不存在"),
    FIELD_DEF_CODE_DUPLICATED(40007, "字段编码在该产品类型当前版本中已存在"),
    FIELD_DEF_VERSION_IMMUTABLE(40008, "历史版本字段定义只读，请基于当前版本修改"),
    ATTACH_TYPE_NOT_FOUND(40009, "附件类型不存在"),
    ATTACH_TYPE_CODE_DUPLICATED(40010, "附件编码在该产品类型下已存在"),
    PRODUCT_TYPE_DISABLED(40011, "产品类型已停用"),
    PRODUCT_FIELD_REQUIRED(40012, "产品申报必填字段未填写：%s"),
    PRODUCT_FIELD_NOT_IN_SNAPSHOT(40013, "字段编码不在产品快照的字段定义范围内：%s"),
    PRODUCT_NOT_EDITABLE(40014, "产品已提交，仅草稿状态可修改"),
    PRODUCT_CATALOG_NOT_FOUND(40015, "产品目录不存在"),
    PRODUCT_CATALOG_CODE_DUPLICATED(40016, "产品目录编码已存在"),
    PRODUCT_APPROVAL_TEMPLATE_UNAVAILABLE(40017, "无可用审批模板，无法提交审批"),
    PRODUCT_APPROVAL_INSTANCE_NOT_FOUND(40018, "产品审批实例不存在"),
    PRODUCT_APPROVAL_FILE_FAILED(40019, "审批单文件生成失败"),
    PRODUCT_FIELD_VALUE_INVALID(40020, "产品字段值不合法：%s"),
    PRODUCT_ISSUE_INCOMPLETE(40021, "产品发行信息不完整：%s"),
    PRODUCT_ATTACHMENT_FORBIDDEN(40022, "发行信息补充完整后方可生成或上传附件"),
    PRODUCT_ATTACHMENT_REQUIRED_MISSING(40023, "必需附件未齐备：%s"),
    PRODUCT_ATTACHMENT_TYPE_NOT_GENERABLE(40024, "该附件类型不可生成，仅支持上传"),
    PRODUCT_ISSUE_SUBMIT_FORBIDDEN(40025, "当前状态不可提交发行审批"),
    PRODUCT_GEN_BATCH_NOT_FOUND(40026, "文件生成批次不存在"),
    PRODUCT_GEN_BATCH_RETRY_FORBIDDEN(40027, "仅部分成功或全部失败的批次可续生成"),
    PRODUCT_ISSUE_LOCKED(40028, "发行信息已完整，申报基础信息已锁定，请走产品变更流程"),
    DOC_TEMPLATE_NOT_FOUND(40029, "文档模板不存在"),
    DOC_TEMPLATE_CODE_DUPLICATED(40030, "文档模板编码已存在"),
    DOC_TEMPLATE_PLACEHOLDER_UNMAPPED(40031, "存在未完成映射的占位符，模板不可启用：%s"),
    DOC_TEMPLATE_SCRIPT_REQUIRED(40032, "可生成模板必须绑定已注册的取数脚本"),
    DOC_SCRIPT_NOT_FOUND(40033, "取数脚本未注册：%s"),
    DOC_SCRIPT_PARAM_INVALID(40034, "取数脚本参数不合法：%s"),
    DOC_SCRIPT_TIMEOUT(40035, "取数脚本执行超时：%s"),
    DOC_SCRIPT_SQL_FORBIDDEN(40036, "运行时禁止执行自由输入 SQL：%s"),
    DOC_TEMPLATE_TYPE_NOT_GENERATABLE(40037, "固定文件类型模板不可用于附件生成"),
    PRODUCT_FILE_NOT_FOUND(40038, "产品文件不存在"),
    PRODUCT_FILE_DELETE_FORBIDDEN(40039, "文件已被审批引用，不可删除"),
    PRODUCT_FILE_REGENERATE_FORBIDDEN(40040, "该文件不支持重新生成"),
    PRODUCT_SHELF_FORBIDDEN(40041, "仅发行审批通过的产品可上架"),
    PRODUCT_SHELF_CHANNEL_MISSING(40042, "上架前须至少存在一条已发布渠道"),
    PRODUCT_SHELF_ORG_MISSING(40043, "上架前须配置可售机构"),
    PRODUCT_SHELF_DATE_INVALID(40044, "不在发行日期范围内，不可上架"),
    PRODUCT_SHELF_PLAN_NOT_FOUND(40045, "定时上下架计划不存在"),
    PRODUCT_SHELF_PLAN_STATUS_CONFLICT(40046, "定时上下架计划状态冲突，仅待执行计划可取消"),
    PRODUCT_CHANGE_FORBIDDEN(40047, "当前状态不可发起产品变更"),
    PRODUCT_CHANGE_VERSION_NOT_FOUND(40048, "产品变更版本不存在"),
    PRODUCT_CHANGE_STATUS_CONFLICT(40049, "产品变更状态冲突，已生效版本不可覆盖"),
    PRODUCT_CHANGE_ITEMS_EMPTY(40050, "变更项为空，请先填写变更内容"),
    PRODUCT_CHANGE_STOCK_IMPACT_UNCONFIRMED(40051, "利率、期限等关键要素变更须确认存量业务影响"),
    PRODUCT_CHANGE_FORCE_FORBIDDEN(40052, "仅超级管理员可发起强制变更"),
    PRODUCT_SALE_UNAVAILABLE(40053, "产品未上架，无可售信息"),
    PRODUCT_CHANNEL_NOT_FOUND(40054, "产品销售渠道不存在"),
    DOC_TEMPLATE_PARAM_REQUIRED(40055, "取数逻辑缺少必需入参：%s"),
    DOC_TEMPLATE_PLACEHOLDER_UNRESOLVED(40056, "占位符未完成映射或取数逻辑未返回对应字段，文件生成失败：%s"),
    DOC_TEMPLATE_RESULT_FIELD_INVALID(40057, "映射的结果字段不属于取数逻辑输出：%s"),

    // ==================== 50000–59999 存款中心 ====================
    DEPOSIT_ACCOUNT_NOT_FOUND(50000, "存款账户不存在"),
    DEPOSIT_TXN_STATE_CONFLICT(50001, "交易状态冲突"),

    // ==================== 60000–69999 营销中心 ====================
    MARKETING_ACTIVITY_NOT_FOUND(60000, "营销活动不存在"),
    MARKETING_STATE_CONFLICT(60001, "营销活动状态冲突"),

    // ==================== 70000–79999 监管报送 ====================
    REPORT_TASK_NOT_FOUND(70000, "报送任务不存在"),
    REPORT_STATE_CONFLICT(70001, "报送状态冲突"),

    // ==================== 80000–89999 批量调度 ====================
    BATCH_JOB_NOT_FOUND(80000, "批量作业不存在"),
    BATCH_EXECUTE_FAILED(80001, "批量作业执行失败");

    private final int code;
    private final String msg;

    ErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public static ErrorCode fromCode(int code) {
        for (ErrorCode item : values()) {
            if (item.code == code) {
                return item;
            }
        }
        return SYSTEM_ERROR;
    }
}
