package com.target.ufs.product.service.impl.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.response.audit.AuditTypeCountVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.mapper.audit.AurumAuditLogMapper;
import com.target.ufs.product.service.audit.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 审计日志 Service 实现（v2.0.0 扩展）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AurumAuditLogMapper auditLogMapper;

    @Override
    public void save(AurumAuditLog auditLog) {
        auditLogMapper.insert(auditLog);
    }

    @Override
    public Page<AurumAuditLog> page(Integer pageNum, Integer pageSize,
                                    String bizType, String httpMethod, String operationType,
                                    String operatorId, String resultFlag, String keyword,
                                    String createdAtStart, String createdAtEnd) {
        Page<AurumAuditLog> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumAuditLog> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(bizType), AurumAuditLog::getBizType, bizType)
                .eq(StringUtils.hasText(httpMethod), AurumAuditLog::getHttpMethod, httpMethod)
                .eq(StringUtils.hasText(operationType), AurumAuditLog::getOperationType, operationType)
                .eq(StringUtils.hasText(operatorId), AurumAuditLog::getOperatorId, operatorId)
                .eq(StringUtils.hasText(resultFlag), AurumAuditLog::getResultFlag, resultFlag)
                .and(StringUtils.hasText(keyword), x -> x
                        .like(AurumAuditLog::getRequestUri, keyword)
                        .or()
                        .like(AurumAuditLog::getOperationDesc, keyword))
                .ge(StringUtils.hasText(createdAtStart), AurumAuditLog::getCreatedAt,
                        ProductDateRangeUtils.toDayStart(createdAtStart))
                .le(StringUtils.hasText(createdAtEnd), AurumAuditLog::getCreatedAt,
                        ProductDateRangeUtils.toDayEnd(createdAtEnd))
                .orderByDesc(AurumAuditLog::getCreatedAt);
        return auditLogMapper.selectPage(page, w);
    }

    @Override
    public AurumAuditLog detail(Long id) {
        AurumAuditLog log = auditLogMapper.selectById(id);
        if (log == null) throw new BizException(ErrorCodeEnum.AUDIT_LOG_NOT_EXIST);
        return log;
    }

    @Override
    public AuditTypeCountVO typeCount(String bizType, String httpMethod, String operatorId,
                                      String resultFlag, String createdAtStart, String createdAtEnd) {
        LambdaQueryWrapper<AurumAuditLog> base = new LambdaQueryWrapper<>();
        base.eq(StringUtils.hasText(bizType), AurumAuditLog::getBizType, bizType)
                .eq(StringUtils.hasText(httpMethod), AurumAuditLog::getHttpMethod, httpMethod)
                .eq(StringUtils.hasText(operatorId), AurumAuditLog::getOperatorId, operatorId)
                .eq(StringUtils.hasText(resultFlag), AurumAuditLog::getResultFlag, resultFlag)
                .ge(StringUtils.hasText(createdAtStart), AurumAuditLog::getCreatedAt,
                        ProductDateRangeUtils.toDayStart(createdAtStart))
                .le(StringUtils.hasText(createdAtEnd), AurumAuditLog::getCreatedAt,
                        ProductDateRangeUtils.toDayEnd(createdAtEnd));

        Map<String, String> counts = new LinkedHashMap<>();
        counts.put("ALL", String.valueOf(auditLogMapper.selectCount(base)));

        for (AuditOperationTypeEnum e : AuditOperationTypeEnum.values()) {
            LambdaQueryWrapper<AurumAuditLog> w = new LambdaQueryWrapper<>();
            w.eq(StringUtils.hasText(bizType), AurumAuditLog::getBizType, bizType)
                    .eq(StringUtils.hasText(httpMethod), AurumAuditLog::getHttpMethod, httpMethod)
                    .eq(StringUtils.hasText(operatorId), AurumAuditLog::getOperatorId, operatorId)
                    .eq(StringUtils.hasText(resultFlag), AurumAuditLog::getResultFlag, resultFlag)
                    .ge(StringUtils.hasText(createdAtStart), AurumAuditLog::getCreatedAt,
                            ProductDateRangeUtils.toDayStart(createdAtStart))
                    .le(StringUtils.hasText(createdAtEnd), AurumAuditLog::getCreatedAt,
                            ProductDateRangeUtils.toDayEnd(createdAtEnd))
                    .eq(AurumAuditLog::getOperationType, e.getCode());
            counts.put(e.getCode(), String.valueOf(auditLogMapper.selectCount(w)));
        }

        AuditTypeCountVO vo = new AuditTypeCountVO();
        vo.setCounts(counts);
        return vo;
    }

    // ==================== v2.0.0 新增：显式追加 ====================

    @Override
    public void appendCreate(String bizType, String bizId,
                             String operatorId, String now, String description) {
        append(bizType, bizId, operatorId, now,
                AuditOperationTypeEnum.CREATE.getCode(), description);
    }

    @Override
    public void appendUpdate(String bizType, String bizId,
                             String operatorId, String now, String description) {
        append(bizType, bizId, operatorId, now,
                AuditOperationTypeEnum.UPDATE.getCode(), description);
    }

    @Override
    public void appendDelete(String bizType, String bizId,
                             String operatorId, String now, String description) {
        append(bizType, bizId, operatorId, now,
                AuditOperationTypeEnum.DELETE.getCode(), description);
    }

    /** 内部统一构造（{@code AuditLogAspect} 之外的显式路径） */
    private void append(String bizType, String bizId, String operatorId, String now,
                        String operationType, String description) {
        AurumAuditLog log = new AurumAuditLog();
        log.setLogCode(UUID.randomUUID().toString().replace("-", ""));
        log.setBizType(bizType);
        log.setBizId(bizId);
        log.setProductId(bizId);               // 产品主键与业务主键一致（本场景）
        log.setOperationType(operationType);
        log.setOperatorId(operatorId);
        log.setOperationDesc(description);
        log.setResultFlag("SUCCESS");
        log.setSourceChannel("SERVICE");
        log.setCreatedAt(now);
        // traceId 从 MDC 读取（TraceIdFilter 已写入，跨 Filter → Controller → Service 贯通）
        String traceId = MDC.get(HeaderConstants.TRACE_ID_MDC_KEY);
        if (StringUtils.hasText(traceId)) {
            log.setTraceId(traceId);
        }
        auditLogMapper.insert(log);
    }
}
