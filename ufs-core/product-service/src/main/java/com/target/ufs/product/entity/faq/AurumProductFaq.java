package com.target.ufs.product.entity.faq;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 产品 FAQ 表
 */
@Data
@TableName("aurum_product_faq")
public class AurumProductFaq {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String question;
    private String answer;
    private String sortOrder;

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