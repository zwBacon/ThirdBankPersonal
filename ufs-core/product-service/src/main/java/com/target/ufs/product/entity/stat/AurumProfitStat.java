package com.target.ufs.product.entity.stat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_profit_stat")
public class AurumProfitStat {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String statDate;
    private String productId;
    private String productCode;
    private String productName;
    private String costRate;
    private String yieldRate;
    private String spreadRate;
    private String volume;
    private String profitAmount;
    private String trendType;
    private String trendValue;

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