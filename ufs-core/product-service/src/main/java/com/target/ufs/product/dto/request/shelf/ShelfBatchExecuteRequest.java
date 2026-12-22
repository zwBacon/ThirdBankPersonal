package com.target.ufs.product.dto.request.shelf;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 文档 3.12.5 批量执行上下架（M5）
 * - 强类型替换原 Map<String,Object>，避免 ClassCastException
 * - ids 允许前端传 ["1","2"] 或 [1,2]，Jackson 自动转 Long
 */
@Data
public class ShelfBatchExecuteRequest {

    @NotEmpty(message = "任务ID列表不能为空")
    private List<Long> ids;

    private String ipAddress;
}