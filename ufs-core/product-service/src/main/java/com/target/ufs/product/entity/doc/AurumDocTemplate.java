package com.target.ufs.product.entity.doc;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板（1 份说明书 + 9 大附件模板，aurum_doc_template）。
 */
@Data
@TableName("aurum_doc_template")
public class AurumDocTemplate implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String templateCode;
    private String templateName;
    private String docType;
    /** 冗余字典 DOC_TYPE 中文标签 */
    private String docTypeLabel;
    private String businessLine;
    private String productType;
    private String templateVersion;
    private String content;
    private String variableMapping;
    /** DRAFT / PUBLISHED / DEPRECATED */
    private String status;
    private String publishedAt;
    private String deprecatedAt;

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
