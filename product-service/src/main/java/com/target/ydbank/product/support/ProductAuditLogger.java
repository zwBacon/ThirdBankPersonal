package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.TraceIdUtil;
import com.target.ydbank.product.entity.PrdAuditLog;
import com.target.ydbank.product.mapper.PrdAuditLogMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 产品审计写入器：统一填充模块编码、操作人与 traceId，日志只增不改不删。
 * <p>
 * 依据《全局规约》6.6、《产品中心》11.8、11.10：上下架、要素变更与强制变更全程审计。
 */
@Component
public class ProductAuditLogger {

    /** 审计目标类型：产品主表 */
    public static final String TARGET_PRODUCT = "prd_product";

    /** 审计目标类型：产品变更版本 */
    public static final String TARGET_VERSION = "prd_product_version";

    private final PrdAuditLogMapper prdAuditLogMapper;

    public ProductAuditLogger(PrdAuditLogMapper prdAuditLogMapper) {
        this.prdAuditLogMapper = prdAuditLogMapper;
    }

    /**
     * 写入一条审计日志。
     */
    public void log(String operateType, String targetType, String targetId, String targetName,
                    String beforeValue, String afterValue, String remark) {
        PrdAuditLog auditLog = new PrdAuditLog();
        auditLog.setModuleCode(ProductConstants.MODULE_CODE);
        auditLog.setOperatorId(UserContextHolder.get());
        auditLog.setOperateTime(LocalDateTime.now());
        auditLog.setOperateType(operateType);
        auditLog.setTargetType(targetType);
        auditLog.setTargetId(targetId);
        auditLog.setTargetName(targetName);
        auditLog.setBeforeValue(beforeValue);
        auditLog.setAfterValue(afterValue);
        auditLog.setTraceId(TraceIdUtil.getTraceId());
        auditLog.setRemark(remark);
        prdAuditLogMapper.insert(auditLog);
    }
}
