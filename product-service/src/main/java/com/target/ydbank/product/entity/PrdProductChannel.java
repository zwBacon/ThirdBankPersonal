package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 产品销售渠道，对应 prd_product_channel：可售渠道与渠道发布状态。
 * <p>
 * 依据《附录 A.3》、《产品中心》11.8：渠道发布状态随上下架管理维护。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_channel")
public class PrdProductChannel extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 渠道编码 */
    private String channelCode;

    /** 渠道名称 */
    private String channelName;

    /** 发布状态：UNPUBLISHED-未发布 / PUBLISHED-已发布 / OFFLINE-已下线 */
    private String publishStatus;

    /** 发布时间 */
    private LocalDateTime publishTime;

    /** 备注 */
    private String remark;
}
