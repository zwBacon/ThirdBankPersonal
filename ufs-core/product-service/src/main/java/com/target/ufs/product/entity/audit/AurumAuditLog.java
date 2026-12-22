package com.target.ufs.product.entity.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("aurum_audit_log")
public class AurumAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String logCode;
    private String bizModule;
    private String bizType;
    private String bizId;

    /** HTTP 方法：POST / PUT / DELETE / GET */
    private String httpMethod;

    /** 操作类型：CREATE / UPDATE / DELETE / ... */
    private String operationType;

    private String operationDesc;
    private String productId;
    private String productCode;
    private String productName;
    private String oldValue;
    private String newValue;
    private String changes;
    private String resultFlag;
    private String errorMsg;
    private String operatorId;
    private String operatorName;
    private String operatorRole;
    private String ipAddress;
    private String sourceChannel;
    private String requestId;
    private String requestUri;
    private String requestParams;
    private String userAgent;
    private String createdAt;

    /** 1-C 新增：链路追踪 ID（网关 X-Trace-Id 透传，来自 MDC） */
    private String traceId;
}
