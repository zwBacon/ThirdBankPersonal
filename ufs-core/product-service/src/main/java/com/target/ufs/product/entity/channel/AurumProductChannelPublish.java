package com.target.ufs.product.entity.channel;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_channel_publish")
public class AurumProductChannelPublish {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String channelCode;
    private String publishFlag;
    private String displayTag;
    private String pinnedFlag;
    private String publishAt;

    /* ==================== v2.2 渠道发布（契约 §2.4 publish-channel） ==================== */
    /** PUBLISHED / NOT_PUBLISHED / OFFLINE */
    private String publishStatus;
    /** 发布绑定的参数版本 */
    private String paramVersionId;
    private String effectiveStart;
    private String effectiveEnd;
    private String operatorId;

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