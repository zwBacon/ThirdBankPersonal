package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 定时上下架计划视图。
 */
@Data
public class ShelfPlanVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 计划 ID */
    private Long id;

    /** 产品 ID */
    private Long productId;

    /** 计划动作 */
    private String planAction;

    /** 计划执行时间 */
    private LocalDateTime planTime;

    /** 计划状态 */
    private String status;

    /** 实际执行时间 */
    private LocalDateTime executedTime;

    /** 失败原因 */
    private String failReason;

    /** 备注 */
    private String remark;
}
