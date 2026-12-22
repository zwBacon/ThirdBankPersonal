package com.target.ufs.product.entity.stat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_sales_daily_stat")
public class AurumSalesDailyStat {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String statDate;
    private String productId;
    private String productCode;
    private String productName;
    private String channelCode;
    private String salesAmount;
    private String salesCount;
    private String customerCount;
    private String newCustomerCount;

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