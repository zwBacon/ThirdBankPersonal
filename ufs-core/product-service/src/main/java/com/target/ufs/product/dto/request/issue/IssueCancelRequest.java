package com.target.ufs.product.dto.request.issue;

import lombok.Data;

/** 文档 3.9.7 取消发行 */
@Data
public class IssueCancelRequest {
    private String cancelReason;
}