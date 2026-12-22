package com.target.ufs.product.entity.dict;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_dict_item")
public class AurumDictItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String typeCode;
    private String itemCode;
    private String itemLabel;
    private String itemValue;
    private String itemExtra;
    private String sortOrder;
    private String enabledFlag;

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