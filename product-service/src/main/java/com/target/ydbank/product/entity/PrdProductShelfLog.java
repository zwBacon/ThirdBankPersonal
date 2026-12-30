package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 上下架操作记录，对应 prd_product_shelf_log：上架、下架、渠道发布/下线与定时执行留痕。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_shelf_log")
public class PrdProductShelfLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 操作类型，见 {@code ShelfOperateType} */
    private String operateType;

    /** 操作前上下架状态 */
    private String beforeStatus;

    /** 操作后上下架状态 */
    private String afterStatus;

    /** 渠道范围，逗号分隔的渠道编码 */
    private String channelScope;

    /** 生效时间 */
    private LocalDateTime effectiveTime;

    /** 所属定时计划时间，手动操作为空 */
    private LocalDateTime planTime;

    /** 备注 */
    private String remark;
}
