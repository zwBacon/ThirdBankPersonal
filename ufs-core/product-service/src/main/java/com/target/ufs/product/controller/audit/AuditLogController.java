package com.target.ufs.product.controller.audit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.audit.AuditTypeCountVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.service.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumAuditLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String httpMethod,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String operatorId,
            @RequestParam(required = false) String resultFlag,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String createdAtStart,
            @RequestParam(required = false) String createdAtEnd) {
        // 审计日志默认 20 条（v2.1 文档 4.4�?
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getAuditPageSize() : pageSize;
        return Result.ok(auditLogService.page(pageNum, pageSize, bizType, httpMethod, operationType,
                operatorId, resultFlag, keyword, createdAtStart, createdAtEnd));
    }

    @GetMapping("/type-count")
    public Result<AuditTypeCountVO> typeCount(
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String httpMethod,
            @RequestParam(required = false) String operatorId,
            @RequestParam(required = false) String resultFlag,
            @RequestParam(required = false) String createdAtStart,
            @RequestParam(required = false) String createdAtEnd) {
        return Result.ok(auditLogService.typeCount(bizType, httpMethod, operatorId,
                resultFlag, createdAtStart, createdAtEnd));
    }

    @GetMapping("/{id}")
    public Result<AurumAuditLog> detail(@PathVariable Long id) {
        return Result.ok(auditLogService.detail(id));
    }
}
