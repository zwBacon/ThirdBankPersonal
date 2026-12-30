package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 产品版本，对应 prd_product_version：记录要素变更前后值与生效日期。
 * <p>
 * 依据《产品中心》11.10 与《附录 A.3》：已生效版本不可覆盖，只能再次变更；
 * 变更必须走审批流程，强制变更由超级管理员通道直接生效。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_version")
public class PrdProductVersion extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 版本号，从 1 递增 */
    private Integer versionNo;

    /** 变更类型，见 {@code ChangeType} */
    private String changeType;

    /** 变更原因 */
    private String changeReason;

    /** 变更前要素快照，JSON 格式 */
    private String beforeValue;

    /** 变更后要素快照，JSON 格式 */
    private String afterValue;

    /** 变更生效日期 */
    private LocalDate effectiveDate;

    /** 变更状态，见 {@code ChangeStatus} */
    private String changeStatus;

    /** 关联审批实例 ID */
    private Long instanceId;

    /** 备注 */
    private String remark;
}
