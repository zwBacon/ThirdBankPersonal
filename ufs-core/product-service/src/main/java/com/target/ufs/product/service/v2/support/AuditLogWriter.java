package com.target.ufs.product.service.v2.support;

import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.audit.AurumAuditLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 审计写入（aurum_audit_log），每动作 1 条，与业务写同事务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogWriter {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AurumAuditLogMapper auditLogMapper;
    private final UserContext userContext;

    public void success(String actionCode, String operationType, AurumProduct product,
                        String desc, String oldValue, String newValue) {
        write(actionCode, operationType, product, desc, oldValue, newValue, "0", null);
    }

    public void failure(String actionCode, String operationType, AurumProduct product,
                        String desc, String errorMsg) {
        write(actionCode, operationType, product, desc, null, null, "1", errorMsg);
    }

    private void write(String actionCode, String operationType, AurumProduct product,
                       String desc, String oldValue, String newValue,
                       String resultFlag, String errorMsg) {
        try {
            AurumAuditLog audit = new AurumAuditLog();
            audit.setLogCode("PC_V2_" + actionCode.toUpperCase().replace('-', '_'));
            audit.setBizModule("PRODUCT");
            audit.setBizType("PRODUCT_ACTION");
            audit.setBizId(product != null ? product.getProductCode() : null);
            audit.setOperationType(operationType);
            audit.setOperationDesc(desc);
            if (product != null) {
                audit.setProductId(product.getId() == null ? null : String.valueOf(product.getId()));
                audit.setProductCode(product.getProductCode());
                audit.setProductName(product.getProductName());
            }
            audit.setOldValue(oldValue);
            audit.setNewValue(newValue);
            audit.setResultFlag(resultFlag);
            audit.setErrorMsg(errorMsg);
            audit.setOperatorId(userContext.getOperatorIdStr());
            audit.setOperatorName(userContext.getOperatorName());
            audit.setOperatorRole(userContext.getOperatorRole());
            audit.setCreatedAt(LocalDateTime.now().format(TS));
            fillRequest(audit);
            auditLogMapper.insert(audit);
        } catch (Exception e) {
            // 审计失败不阻断主业务，但必须留痕
            log.error("v2 审计写入失败 action={} product={}", actionCode,
                    product == null ? null : product.getProductCode(), e);
        }
    }

    private void fillRequest(AurumAuditLog log) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes sra) {
            HttpServletRequest req = sra.getRequest();
            log.setHttpMethod(req.getMethod());
            log.setRequestUri(req.getRequestURI());
            log.setIpAddress(req.getRemoteAddr());
            log.setUserAgent(req.getHeader("User-Agent"));
            log.setSourceChannel(req.getHeader("X-Source-Channel"));
            log.setRequestId(req.getHeader("X-Request-Id"));
            log.setTraceId(req.getHeader("X-Trace-Id"));
        }
    }
}
