package com.target.ufs.product.entity.sale;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 销售文件（1 份说明书 + 9 大附件，aurum_sale_file）。
 */
@Data
@TableName("aurum_sale_file")
public class AurumSaleFile implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String productId;
    private String productVersionId;
    private String fileType;
    private String fileName;
    private String fileUrl;
    private String fileSize;
    private String mimeType;
    /** UPLOADED / GENERATED */
    private String source;
    private String templateId;
    private String templateVersion;
    private String completenessFlag;
    private String completenessCheckedAt;
    private String generatedBy;
    private String generatedAt;
    private String approvalInstanceId;

    /* ==================== v2.2 1+9 版本化（契约 §2.7） ==================== */
    /** 绑定参数版本（新口径；product_version_id 为旧列保留） */
    private String paramVersionId;
    /** 文件版本号（同一 paramVersion 下递增） */
    private Integer fileVersion;
    /** 是否必传（快照自附件规则） */
    private String requiredFlag;
    /** 规则来源：PRODUCT_TYPE */
    private String ruleSource;
    /** 规则版本 */
    private String ruleVersion;
    /** PENDING / PASSED / FAILED / WAIVED */
    private String verifyStatus;
    private String waiveReason;
    private String reviewer;
    private String reviewTime;
    /** 文件摘要（SHA-256） */
    private String fileHash;
    /** 文档模板版本 */
    private String docTemplateVersion;

    /** 展示用：字典 DOC_TYPE 中文标签（非表字段） */
    @TableField(exist = false)
    private String fileTypeLabel;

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
