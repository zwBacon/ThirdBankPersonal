package com.target.ufs.product.common.enums;

import lombok.Getter;
import com.target.ufs.common.core.error.ErrorCode;

/**
 * 产品中心统一业务错误码。
 *
 * <p>编码规则：{@code P{域2位}{序号3位}}</p>
 *
 * <p>域分配（v2.0.0 更新，与 API_CONTRACT v1.0.3 §2.1 对齐，共 24 段 P）：</p>
 * <ul>
 *   <li><b>1xxx</b> 业务：01产品 02模板 03字典 04参数 05FAQ 06利率 07费率 08发行
 *       09额度 10渠道 11上下架 12生命周期 13到期 14续作 15提醒
 *       16统计 17客户持有 18变更 19版本 20审批 21审计</li>
 *   <li><b>22 特性集</b>（v2.0.0 新增）：P22001~P22004</li>
 *   <li><b>23 字段校验</b>（v2.0.0 新增）：P23001~P23003</li>
 *   <li><b>24 产品编码</b>（v2.0.0 新增）：P24001~P24002</li>
 *   <li><b>4xxx</b> 参数 / 认证：4001 参数校验失败 4010 未认证 4030 无权限</li>
 *   <li><b>5xxx</b> 系统：5001 系统异常</li>
 * </ul>
 *
 * <p>含 {@code {}} 的错误码必须通过多参构造器使用，仅通过 IDE + code review 约定保证，不做运行时强制。</p>
 *
 * @deprecated 待迁移 到 bank-common（TODO：P1xxx 部分由各服务自持扩展，P4xxx/P5xxx 收口 common）
 */
@Getter
public enum ErrorCodeEnum implements ErrorCode {

    // ========== 01 产品 ==========
    PRODUCT_NOT_EXIST("P01001", "产品不存在"),
    PRODUCT_CODE_DUPLICATE("P01002", "产品编码已存在"),
    PRODUCT_STATUS_NOT_EDITABLE("P01003", "产品状态不允许修改"),
    PRODUCT_CONCURRENT_MODIFIED("P01004", "数据已被他人修改，请刷新后重试"),
    PRODUCT_MIN_AMOUNT_INVALID("P01005", "起购金额必须大于 0"),
    PRODUCT_DELETE_STATUS_INVALID("P01006", "只有草稿或已归档的产品允许删除"),
    PRODUCT_SOURCE_NOT_EXIST("P01007", "源产品不存在"),
    PRODUCT_HAS_HOLDING("P01008", "产品已存在持有客户，不能删除"),
    PRODUCT_EXPORT_LIMIT("P01009", "导出数据量超过上限（单次最多 {} 条）"),
    PRODUCT_ID_LIST_EMPTY("P01010", "产品ID列表不能为空"),
    PRODUCT_ID_LIST_FORMAT_INVALID("P01011", "产品ID列表格式不合法"),
    PRODUCT_STATUS_TRANSIT_INVALID("P01012", "状态流转不合法: {} → {}"),

    // ========== 02 模板 ==========
    TEMPLATE_NOT_EXIST("P02001", "模板不存在"),
    TEMPLATE_CODE_DUPLICATE("P02002", "模板编码已存在"),
    TEMPLATE_SYSTEM_CANNOT_UPDATE("P02003", "系统内置模板不允许修改"),
    TEMPLATE_SYSTEM_CANNOT_DELETE("P02004", "系统内置模板不允许删除"),

    // ========== 03 字典 ==========
    DICT_ITEM_CODE_DUPLICATE("P03001", "字典项编码已存在"),
    DICT_ITEM_NOT_EXIST("P03002", "字典项不存在"),
    DICT_ITEM_REFERENCED("P03003", "字典项已被业务引用，不能删除"),

    // ========== 05 FAQ ==========
    FAQ_NOT_EXIST("P05001", "FAQ不存在"),
    FAQ_PRODUCT_ID_EMPTY("P05002", "产品ID不能为空"),

    // ========== 06 利率 ==========
    RATE_AMOUNT_INVALID("P06001", "金额必须大于 0"),
    RATE_AMOUNT_TIER_NOT_EXIST("P06002", "金额档位不存在"),
    RATE_FORMAT_INVALID("P06003", "利率格式必须为合法数字"),
    RATE_TIER_EMPTY("P06004", "阶梯利率不能为空"),

    // ========== 07 费率 ==========
    FEE_NAME_EMPTY("P07001", "费用名称不能为空"),
    FEE_VALUE_INVALID("P07002", "{} 必须为合法数字"),
    FEE_VALUE_NEGATIVE("P07003", "{} 不能为负数"),
    FEE_DISCOUNT_INVALID("P07004", "折扣比例必须为合法数字"),
    FEE_DISCOUNT_RANGE("P07005", "折扣比例必须在 0 到 1 之间"),
    FEE_WAIVER_NAME_EMPTY("P07006", "减免规则名称不能为空"),
    FEE_SCENE_INVALID("P07007", "场景值不合法"),

    // ========== 08 发行 ==========
    ISSUE_NOT_EXIST("P08001", "发行批次不存在"),
    ISSUE_CODE_DUPLICATE("P08002", "发行批次编码已存在"),
    ISSUE_STATUS_NOT_EDITABLE("P08003", "仅待发行批次允许修改"),
    ISSUE_DELETE_STATUS_INVALID("P08004", "仅待发行批次允许删除"),
    ISSUE_COMPLIANCE_STATUS_INVALID("P08005", "仅待发行状态允许合规检查"),
    ISSUE_START_STATUS_INVALID("P08006", "仅待发行状态允许启动"),
    ISSUE_COMPLIANCE_NOT_PASS("P08007", "合规检查未通过，不能启动发行"),
    ISSUE_CANCEL_STATUS_INVALID("P08008", "仅待发行或发行中状态允许取消"),
    ISSUE_AMOUNT_INVALID("P08009", "发行金额必须为合法数字"),
    ISSUE_AMOUNT_MUST_POSITIVE("P08010", "发行金额必须大于 0"),
    ISSUE_RATE_INVALID("P08011", "发行利率必须为合法数字"),
    ISSUE_RATE_RANGE("P08012", "发行利率必须在 0 到 100 之间"),
    ISSUE_DATE_FORMAT_INVALID("P08013", "募集日期格式必须为 yyyyMMdd"),
    ISSUE_DATE_ORDER_INVALID("P08014", "募集结束日期不能早于开始日期"),

    // ========== 09 额度 ==========
    QUOTA_NOT_EXIST("P09001", "额度不存在"),
    QUOTA_ISSUE_NOT_EXIST("P09002", "发行批次不存在"),
    QUOTA_ALREADY_EXIST("P09003", "该发行批次已存在额度配置"),
    QUOTA_TOTAL_LESS_THAN_USED("P09004", "总额度不能小于已售额度加冻结额度"),
    QUOTA_OCCUPY_INSUFFICIENT("P09005", "剩余额度不足，冻结失败"),
    QUOTA_CONFIRM_INSUFFICIENT("P09006", "剩余额度不足，确认失败"),
    QUOTA_RELEASE_OVER_FROZEN("P09007", "释放金额不能大于冻结额度"),
    QUOTA_CONFIRM_OVER_FROZEN("P09008", "确认金额不能大于冻结额度"),
    QUOTA_ADJUST_NEGATIVE("P09009", "调整后的总额度不能为负数"),
    QUOTA_ADJUST_LESS_THAN_USED("P09010", "调整后的总额度不能小于已售额度加冻结额度"),
    QUOTA_FIELD_EMPTY("P09011", "{} 不能为空"),
    QUOTA_FIELD_INVALID("P09012", "{} 必须为合法数字"),
    QUOTA_FIELD_MUST_POSITIVE("P09013", "{} 必须大于 0"),
    QUOTA_FIELD_NEGATIVE("P09014", "{} 不能为负数"),
    QUOTA_ALLOC_SUM_EXCEED("P09015", "分配额度合计不能大于总额度"),
    QUOTA_ALLOC_LESS_THAN_USED("P09016", "分配额度不能小于该渠道已售加冻结金额: {}"),
    QUOTA_ALLOC_CANNOT_DELETE("P09017", "分配额度不能删除（存在已售或冻结）: {}"),
    QUOTA_ALLOC_DUPLICATE("P09018", "分配明细重复: {}"),
    QUOTA_THRESHOLD_RANGE("P09019", "预警阈值必须在 0 到 100 之间"),
    QUOTA_THRESHOLD_INVALID("P09020", "预警阈值必须为整数"),


    // ========== 09 额度 · v2.1.0 冻结记录（新增） ==========
    QUOTA_FREEZE_RECORD_NOT_EXIST("P09021", "冻结记录不存在"),
    QUOTA_FREEZE_RECORD_CLOSED("P09022", "冻结记录已关闭"),
    QUOTA_BIZ_NO_CONFLICT("P09023", "同一业务单号金额不一致，幂等冲突"),
    QUOTA_ALLOC_NOT_EXIST("P09024", "分配记录不存在"),

    // ========== 10 渠道 ==========
    CHANNEL_NOT_EXIST("P10001", "渠道不存在"),
    CHANNEL_CODE_DUPLICATE("P10002", "渠道编码已存在"),
    CHANNEL_DISABLED("P10003", "渠道未启用，不能发布产品"),
    CHANNEL_HAS_PUBLISHED("P10004", "渠道下存在已发布产品，不能删除"),
    CHANNEL_MATRIX_EMPTY("P10005", "产品ID列表不能为空"),
    CHANNEL_MATRIX_TOO_MANY("P10006", "产品ID列表超过 100 个"),

    // ========== 11 上下架 ==========
    SHELF_NOT_EXIST("P11001", "上下架任务不存在"),
    SHELF_ACTION_INVALID("P11002", "上下架动作只能为 ON_SHELF 或 OFF_SHELF"),
    SHELF_STATUS_NOT_EXECUTABLE("P11003", "只有待执行任务可以执行"),
    SHELF_APPROVAL_NOT_PASSED("P11004", "该上下架任务需要审批通过后才能执行"),
    SHELF_STATUS_NOT_DELETABLE("P11005", "只有待执行任务可以删除"),

    // ========== 13 到期 ==========
    EXPIRE_RECORD_NOT_EXIST("P13001", "到期记录不存在"),
    EXPIRE_RECORD_HANDLED("P13002", "到期记录已处理"),
    EXPIRE_REMIND_CHANNEL_EMPTY("P13003", "提醒渠道不能为空"),
    EXPIRE_CALENDAR_PARAM_INVALID("P13004", "年月参数不合法"),

    // ========== 14 续作 ==========
    RENEW_HOLDING_NOT_EXIST("P14001", "客户持有记录不存在"),
    RENEW_RECORD_NOT_EXIST("P14002", "续作记录不存在"),
    RENEW_RECORD_CANCELLED("P14003", "续作记录已取消"),

    // ========== 15 提醒 ==========
    REMINDER_RULE_NOT_EXIST("P15001", "提醒规则不存在"),
    REMINDER_RULE_DISABLED("P15002", "提醒规则未启用"),
    REMINDER_SUCCESS_EXCEED_SENT("P15003", "成功数量不能大于发送数量"),
    REMINDER_CHANNEL_NOT_CONFIGURED("P15004", "渠道未配置在该规则中"),
    REMINDER_COUNT_NEGATIVE("P15005", "{} 不能为负数"),
    REMINDER_COUNT_INVALID("P15006", "{} 必须为整数"),

    // ========== 16 统计 ==========
    PROFIT_STAT_NOT_EXIST("P16001", "收益统计不存在"),
    SALES_STAT_NOT_EXIST("P16002", "销售统计不存在"),
    SALES_AMOUNT_INVALID("P16003", "销售金额必须为合法数字"),
    SALES_COUNT_INVALID("P16004", "统计数量必须为整数"),

    // ========== 18 变更 ==========
    CHANGE_NOT_EXIST("P18001", "产品变更不存在"),
    CHANGE_STATUS_NOT_EDITABLE("P18002", "只有草稿或已驳回的变更允许修改"),
    CHANGE_PRODUCT_CANNOT_CHANGE("P18003", "不允许变更所属产品"),
    CHANGE_STATUS_NOT_DELETABLE("P18004", "只有草稿状态的变更允许删除"),
    CHANGE_STATUS_NOT_SUBMITTABLE("P18005", "只有草稿或已驳回的变更允许提交审批"),
    CHANGE_ALREADY_PENDING("P18006", "该变更已存在进行中的审批实例"),
    CHANGE_STATUS_NOT_APPLICABLE("P18007", "只有审批通过的变更允许应用"),
    CHANGE_ALREADY_APPLIED("P18008", "该变更已应用"),

    // ========== 19 版本 ==========
    VERSION_NOT_EXIST("P19001", "版本不存在"),
    VERSION_BASE_NOT_EXIST("P19002", "对比基准版本不存在"),

    // ========== 20 审批 ==========
    APPROVAL_FLOW_NOT_EXIST("P20001", "审批流不存在"),
    APPROVAL_FLOW_DISABLED("P20002", "审批流未启用"),
    APPROVAL_FLOW_CODE_DUPLICATE("P20003", "审批流编码已存在"),
    APPROVAL_FLOW_HAS_INSTANCE("P20004", "该审批流已存在审批实例，不能删除"),
    APPROVAL_TASK_NOT_EXIST("P20005", "审批任务不存在"),
    APPROVAL_TASK_HANDLED("P20006", "该审批任务已处理"),
    APPROVAL_INSTANCE_NOT_EXIST("P20007", "审批实例不存在"),
    APPROVAL_INSTANCE_FINISHED("P20008", "审批实例已结束"),
    APPROVAL_ACTION_INVALID("P20009", "审批动作只能为 APPROVE 或 REJECT"),
    APPROVAL_ORDER_INVALID("P20010", "必须按审批节点顺序处理"),
    APPROVAL_BIZ_TYPE_INVALID("P20011", "业务类型不合法"),
    APPROVAL_BIZ_ALREADY_PENDING("P20012", "该业务已存在进行中的审批实例"),

    // ========== 21 审计 ==========
    AUDIT_LOG_NOT_EXIST("P21001", "审计日志不存在"),

    // ========== 22 特性集（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.4） ==========
    FEATURE_SET_NOT_EXIST("P22001", "特性集不存在"),
    FEATURE_SET_ALREADY_EXIST("P22002", "特性集已存在"),
    FEATURE_SET_FIELD_INVALID("P22003", "特性集字段非法"),
    FEATURE_SET_VERSION_CONFLICT("P22004", "特性集版本冲突"),

    // ========== 23 字段校验（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.4） ==========
    FIELD_VALIDATION_FAILED("P23001", "字段值不满足校验规则"),
    FIELD_NOT_IN_WHITELIST("P23002", "字段不在白名单内"),
    FIELD_HIDDEN_BUT_SUBMITTED("P23003", "字段隐藏条件不满足但被强制提交"),

    // ========== 24 产品编码（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.4） ==========
    PRODUCT_CODE_RESERVE_FAILED("P24001", "产品编码预占失败"),
    PRODUCT_CODE_RESERVE_EXPIRED("P24002", "产品编码已过期"),

    // ========== 5xxx 三维状态机 / 目录 / 文件 / 披露 / 后评价（v2.1 新增，BACKEND_V2 §6） ==========
    PRODUCT_VERSION_CONFLICT("P5009", "数据版本冲突，请刷新重试"),
    CATALOG_CODE_DUPLICATE("P5010", "目录编码重复"),
    CATALOG_HAS_CHILDREN("P5011", "目录存在子节点，不可删除"),
    CATALOG_REFERENCED("P5012", "目录已被产品引用，不可删除"),
    CATALOG_PARENT_INVALID("P5013", "父目录不存在或形成环"),
    CATALOG_MAPPING_INCOMPLETE("P5014", "目录映射不完整（产品类型/大类/子类/条线），不允许挂产品"),
    CATALOG_HAS_PRODUCTS_CANNOT_MOVE("P5015", "目录已挂载产品，不允许变更上级目录"),
    CATALOG_HAS_PRODUCTS_CANNOT_ADD_CHILD("P5016", "目录已挂载产品，不允许新增子节点"),
    PRODUCT_ACTION_NOT_ALLOWED("P5021", "当前状态不允许该操作：{}"),
    PRODUCT_APPROVAL_LOCKED("P5022", "审批中，禁止修改"),
    SALE_FILE_INCOMPLETE("P5031", "销售文件 1+9 不完整，缺少：{}"),
    DOC_TEMPLATE_NOT_MATCHED("P5032", "未匹配到已发布文档模板"),
    DOC_TEMPLATE_NOT_AVAILABLE("P5041", "模板不存在或已停用"),
    FILE_TYPE_OR_SIZE_INVALID("P5042", "文件类型/大小不合法"),
    PRODUCT_CODE_EXISTS_V2("P5051", "产品编码已存在"),
    DISCLOSURE_PLAN_DATE_INVALID("P5061", "披露计划日期不能早于今天"),
    EVALUATION_ACTION_MISMATCH("P5071", "后评价结论与触发动作不匹配"),

    // ========== 11 产品中心 v2 动作（契约 §2.4） ==========
    GUARD_FAILED("P01100", "动作前置条件未满足"),
    ACTION_STATE_NOT_ALLOWED("P01101", "当前状态不允许该操作"),
    ACTION_APPROVAL_PENDING("P01102", "存在进行中的审批"),
    IDEMPOTENCY_CONFLICT("P01103", "幂等键已被不同请求占用"),
    IDEMPOTENCY_IN_PROGRESS("P01104", "同一请求正在处理中，请勿重复提交"),
    ACTION_APPROVAL_REJECTED("P01105", "审批未通过"),
    FILE_INCOMPLETE("P01106", "销售文件 1+9 不完整"),
    QUOTA_INSUFFICIENT_V2("P01107", "可用额度不足"),
    ISSUE_ESTABLISH_FAILED("P01108", "期次成立条件不满足"),
    PARAM_INVALID_V2("P01109", "参数校验失败"),
    FORBIDDEN_V2("P01110", "无权限访问该操作"),
    IDENTITY_FIELD_READONLY("P01111", "身份字段只读，请走更正流程"),

    // ========== 11 产品中心 v2 批量（契约 §2.12） ==========
    BATCH_SIZE_EXCEED("4013", "批量查询数量超过上限（单次最多 200 条）"),

    // ========== 40 参数 / 认证 / 权限 ==========
    PARAM_INVALID("P4001", "参数校验失败"),
    /** 带明细的参数校验失败：{@code {}} 由具体校验原因填充，避免前端只看到笼统提示 */
    PARAM_INVALID_DETAIL("P4001", "{}"),
    UNAUTHORIZED("P4010", "未认证或凭证已过期"),
    FORBIDDEN("P4030", "无权限访问该操作"),

    // ========== 50 系统 ==========
    SYSTEM_ERROR("P5001", "系统异常，请联系管理员");

    private final String code;
    private final String message;

    ErrorCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
