package com.target.ufs.product.entity.param;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品参数版本快照（aurum_product_param_version）。
 */
@Data
@TableName("aurum_product_param_version")
public class AurumProductParamVersion implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String productId;
    private Integer versionNo;
    private String versionLabel;
    /** CURRENT / APPROVAL_LOCKED / CHANGE / ROLLBACK */
    private String snapshotType;
    /** 参数全量 JSON 快照 */
    private String paramSnapshot;
    /** 审批实例 / 变更单 */
    private String referenceInstanceId;
    private String referenceChangeId;
    private String publishedFlag;
    private String publishedAt;

    /* ==================== v2.2 参数版本五态（契约 §2.14） ==================== */
    /** CONFIGURING / COMPLETED / LOCKED / PUBLISHED / ARCHIVED */
    private String paramVersionStatus;
    private String lockedAt;
    private String lockedBy;
    private String archivedAt;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
