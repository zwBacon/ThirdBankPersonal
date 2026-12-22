package com.target.ufs.product.entity.quota;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_quota_change_log")
public class AurumProductQuotaChangeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String issueId;
    private String quotaId;
    private String allocId;
    private String changeDesc;
    private String oldTotal;
    private String newTotal;
    private String changeAmount;
    private String approvalStatus;
    private String approvalInstanceId;

    /* ========== v2.1.0 新增：冻结记录追踪 ========== */
    /** 关联的冻结记录业务单号（occupy / release / confirm 时填） */
    private String bizNo;
    /** 关联的调整请求幂等号（adjust 时填） */
    private String requestNo;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
