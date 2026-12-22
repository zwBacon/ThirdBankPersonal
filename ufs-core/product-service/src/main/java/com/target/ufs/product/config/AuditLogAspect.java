package com.target.ufs.product.config;

import com.target.ufs.common.core.constant.HeaderConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.product.service.audit.AuditLogService;
import com.target.ufs.common.core.constant.HeaderConstants;
import jakarta.servlet.http.HttpServletRequest;
import com.target.ufs.common.core.constant.HeaderConstants;
import jakarta.servlet.http.HttpServletResponse;
import com.target.ufs.common.core.constant.HeaderConstants;
import lombok.RequiredArgsConstructor;
import com.target.ufs.common.core.constant.HeaderConstants;
import lombok.extern.slf4j.Slf4j;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.aspectj.lang.ProceedingJoinPoint;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.aspectj.lang.annotation.Around;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.aspectj.lang.annotation.Aspect;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.aspectj.lang.reflect.MethodSignature;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.slf4j.MDC;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.stereotype.Component;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.util.StringUtils;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.web.context.request.RequestContextHolder;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.web.multipart.MultipartFile;

import com.target.ufs.common.core.constant.HeaderConstants;
import java.util.ArrayList;
import com.target.ufs.common.core.constant.HeaderConstants;
import java.util.List;
import com.target.ufs.common.core.constant.HeaderConstants;
import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final UserContext userContext;

    @Around("execution(* com.target.ufs.product.controller..*.*(..)) && !within(com.target.ufs.product.controller.audit.AuditLogController)")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            if (req != null && "GET".equalsIgnoreCase(req.getMethod())) {
                return joinPoint.proceed();
            }
        }

        long start = System.currentTimeMillis();
        MethodSignature sig = (MethodSignature) joinPoint.getSignature();
        String className = sig.getDeclaringType().getSimpleName();
        String methodName = sig.getMethod().getName();

        AurumAuditLog auditLog = new AurumAuditLog();
        auditLog.setLogCode(UUID.randomUUID().toString().replace("-", ""));
        auditLog.setBizModule(className);
        auditLog.setRequestParams(safeSerializeArgs(joinPoint.getArgs()));
        auditLog.setSourceChannel("PC");
        auditLog.setOperatorId(userContext.getOperatorIdStr());
        auditLog.setOperatorName(userContext.getOperatorName());
        auditLog.setOperatorRole(userContext.getOperatorRole());
        auditLog.setCreatedAt(ProductDateRangeUtils.nowStr());
        // 1-C 新增：从 MDC 读 traceId（TraceIdFilter 已写入）
        String traceId = MDC.get(HeaderConstants.TRACE_ID_MDC_KEY);
        if (StringUtils.hasText(traceId)) {
            auditLog.setTraceId(traceId);
        }

        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String uri = req.getRequestURI();
            String httpMethod = req.getMethod();
            auditLog.setRequestUri(uri);
            auditLog.setHttpMethod(httpMethod);
            auditLog.setIpAddress(getIp(req));
            auditLog.setUserAgent(limit(req.getHeader("User-Agent"), 500));
            auditLog.setBizType(resolveBizType(uri));
            auditLog.setOperationType(resolveOperationType(httpMethod, uri, methodName));
        }

        try {
            Object result = joinPoint.proceed();
            long cost = System.currentTimeMillis() - start;
            auditLog.setResultFlag("SUCCESS");
            auditLog.setOperationDesc(className + "." + methodName + ", cost=" + cost + "ms");
            safeSave(auditLog);
            return result;
        } catch (Throwable ex) {
            long cost = System.currentTimeMillis() - start;
            auditLog.setResultFlag("FAILED");
            auditLog.setErrorMsg(limit(ex.getMessage(), 1000));
            auditLog.setOperationDesc(className + "." + methodName + ", cost=" + cost + "ms");
            safeSave(auditLog);
            throw ex;
        }
    }

    private void safeSave(AurumAuditLog auditLog) {
        try {
            auditLogService.save(auditLog);
        } catch (Exception e) {
            log.error("审计日志写入失败", e);
        }
    }

    private String safeSerializeArgs(Object[] args) {
        try {
            List<Object> filtered = new ArrayList<>();
            if (args != null) {
                for (Object a : args) {
                    if (a == null) continue;
                    if (a instanceof HttpServletRequest || a instanceof HttpServletResponse || a instanceof MultipartFile) {
                        continue;
                    }
                    filtered.add(a);
                }
            }
            String json = objectMapper.writeValueAsString(filtered);
            return json.length() > 4000 ? "[truncated:" + json.length() + "]" : json;
        } catch (Exception e) {
            return "[unsupported args]";
        }
    }

    /**
     * 1-A 改造后 Controller 前缀已去除 /api/product-center，uri 形如 /products/xxx；
     * 兼容本地直连 context-path 场景（/api/product-center/products/xxx）。
     */
    private String resolveBizType(String uri) {
        if (!StringUtils.hasText(uri)) return "OTHER";
        String path = uri;
        if (path.startsWith("/api/product-center/")) {
            path = path.substring("/api/product-center/".length());
        } else if (path.startsWith("/")) {
            path = path.substring(1);
        }
        int slash = path.indexOf('/');
        String first = slash >= 0 ? path.substring(0, slash) : path;
        return switch (first) {
            case "products" -> "PRODUCT";
            case "product-rates", "rate-change-logs" -> "RATE";
            case "product-fees", "fee-change-logs" -> "FEE";
            case "product-quotas", "quota-change-logs" -> "QUOTA";
            case "product-issues" -> "ISSUE";
            case "channels" -> "CHANNEL";
            case "product-shelves", "product-shelf-logs" -> "SHELF";
            case "product-changes" -> "CHANGE";
            case "approvals", "approval-flows" -> "APPROVAL";
            case "templates" -> "TEMPLATE";
            case "dicts" -> "DICT";
            default -> "OTHER";
        };
    }

    private String resolveOperationType(String httpMethod, String uri, String methodName) {
        if (uri != null) {
            if (uri.contains("/on-shelf") || uri.contains("/batch-shelf")) return "ON_SHELF";
            if (uri.contains("/off-shelf")) return "OFF_SHELF";
            if (uri.contains("/export")) return "EXPORT";
            if (uri.contains("/product-rates")
                    && ("POST".equalsIgnoreCase(httpMethod) || "PUT".equalsIgnoreCase(httpMethod))) {
                return "RATE_CHANGE";
            }
            if (uri.contains("/adjust")) return "QUOTA_ADJUST";
            if (uri.contains("/occupy") || uri.contains("/release") || uri.contains("/confirm")) return "UPDATE";
            if (uri.contains("/submit")) return "SUBMIT";
            if (uri.contains("/apply")) return "APPLY";
            if (uri.contains("/execute")) return "EXECUTE";
        }
        if ("POST".equalsIgnoreCase(httpMethod)) return "CREATE";
        if ("PUT".equalsIgnoreCase(httpMethod)) return "UPDATE";
        if ("DELETE".equalsIgnoreCase(httpMethod)) return "DELETE";
        return "UPDATE";
    }

    private String getIp(HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        ip = req.getHeader("X-Real-IP");
        if (StringUtils.hasText(ip)) return ip;
        return req.getRemoteAddr();
    }

    private String limit(String v, int max) {
        if (v == null) return null;
        return v.length() <= max ? v : v.substring(0, max);
    }
}
