package com.target.ufs.product.entity.param;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_param")
public class AurumProductParam {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String paramScope;
    private String paramGroup;
    private String paramKey;
    private String paramLabel;
    private String paramValue;
    private String paramType;
    private String sortOrder;
    private String requiredFlag;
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