package com.target.ufs.product.entity.channel;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_channel_whitelist")
public class AurumProductChannelWhitelist {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String channelCode;
    private String allowedFlag;
    private String requireVipFlag;
    private String regionLimit;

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