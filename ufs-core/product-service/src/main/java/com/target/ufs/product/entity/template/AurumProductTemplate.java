package com.target.ufs.product.entity.template;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_template")
public class AurumProductTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateCode;
    private String templateName;
    private String productType;
    private String description;
    private String tags;
    private String templateConfig;
    private String usageCount;
    private String systemFlag;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT)
    private String status;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @TableField(fill = FieldFill.INSERT)
    private String templateVersion;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
