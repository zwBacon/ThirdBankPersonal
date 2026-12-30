package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 定时上下架计划，对应 prd_product_shelf_plan：按计划时间触发上架或下架。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_shelf_plan")
public class PrdProductShelfPlan extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 计划动作，见 {@code ShelfPlanAction} */
    private String planAction;

    /** 计划执行时间 */
    private LocalDateTime planTime;

    /** 计划状态，见 {@code ShelfPlanStatus} */
    private String status;

    /** 实际执行时间 */
    private LocalDateTime executedTime;

    /** 执行失败原因 */
    private String failReason;

    /** 备注 */
    private String remark;
}
