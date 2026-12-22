package com.target.ufs.product.service.v2.guard;

import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * guard 求值上下文（只读快照）。
 *
 * <p>由 {@code ProductStateQueryService} / {@code ActionExecutor} 构建；所有字段允许为 null，
 * 缺失数据的规则一律视为“无法判定 → 通过”，避免只读页误报。</p>
 */
@Data
@Builder
public class GuardContext {

    private AurumProduct product;
    private AurumProductParamVersion currentParamVersion;
    private List<AurumProductIssue> issues;

    /** 阶段前置（由 ActionMatrix 计算后回填，供 StateRule 使用） */
    @Builder.Default
    private boolean stageAllowed = true;
    /** 是否存在 PENDING 审批实例 */
    private boolean approvalPending;
    /** 依赖审批是否已通过（只读态默认 true） */
    @Builder.Default
    private boolean approvalApproved = true;
    /** 当前参数版本是否已发布 */
    private boolean paramPublished;
    /** 1+9 必传项是否全部 PASSED/WAIVED */
    private boolean fileComplete;
    /** 额度控制开关 */
    private boolean quotaControl;
    /** 是否已配置产品额度 */
    private boolean quotaConfigured;
    /** 可用额度 */
    private BigDecimal quotaAvailable;
    /** 渠道额度是否已配置（只读态默认 true） */
    @Builder.Default
    private boolean channelQuotaConfigured = true;
    /** 可展示期次数（RAISING/ESTABLISHED/IN_FORCE） */
    private long displayableIssueCount;
    /** 募集中期次数（RAISING） */
    private long raisingIssueCount;
    /** 期次额度是否超额 */
    private boolean issueQuotaExceeded;
    /** 是否存在进行中的变更/更正 */
    private boolean activeChangeOrCorrection;
    /** 是否存在未结清冻结记录 */
    private boolean unsettledQuota;
    /** 目录映射是否完整 */
    @Builder.Default
    private boolean catalogMapped = true;
    /** 是否触碰身份字段（参数保存用） */
    private boolean identityFieldTouched;
    /** 字段规则是否通过 */
    @Builder.Default
    private boolean fieldRulePassed = true;
    /** 文档模板版本是否可用 */
    @Builder.Default
    private boolean templateValid = true;
    /** 生效区间是否合法 */
    @Builder.Default
    private boolean effectiveDateValid = true;
}
