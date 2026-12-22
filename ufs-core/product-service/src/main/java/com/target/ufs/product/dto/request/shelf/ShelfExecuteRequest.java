package com.target.ufs.product.dto.request.shelf;

import lombok.Data;

/**
 * 文档 3.12.3 执行上下架任务（M4）
 * - id 以路径参数为准，body 仅承载 ipAddress
 */
@Data
public class ShelfExecuteRequest {

    private String ipAddress;
}