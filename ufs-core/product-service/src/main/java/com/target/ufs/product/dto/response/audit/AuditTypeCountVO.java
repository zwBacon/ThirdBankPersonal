package com.target.ufs.product.dto.response.audit;

import lombok.Data;
import java.util.Map;

/** 文档 3.27.3 审计日志类型计数 */
@Data
public class AuditTypeCountVO {
    private Map<String, String> counts;
}