package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上下架操作记录视图。
 */
@Data
public class ShelfRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 记录 ID */
    private Long id;

    /** 产品 ID */
    private Long productId;

    /** 操作类型 */
    private String operateType;

    /** 操作前状态 */
    private String beforeStatus;

    /** 操作后状态 */
    private String afterStatus;

    /** 渠道范围 */
    private String channelScope;

    /** 生效时间 */
    private LocalDateTime effectiveTime;

    /** 所属定时计划时间 */
    private LocalDateTime planTime;

    /** 备注 */
    private String remark;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作时间 */
    private LocalDateTime createTime;
}
