package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 定时上下架计划创建请求。
 */
@Data
public class ShelfPlanCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 计划动作：SHELF-上架 / UNSHELF-下架 */
    @NotBlank(message = "计划动作不能为空")
    private String planAction;

    /** 计划执行时间 */
    @NotNull(message = "计划执行时间不能为空")
    private LocalDateTime planTime;

    /** 备注 */
    private String remark;
}
