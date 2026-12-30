package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.TraceIdUtil;
import com.target.ydbank.iam.entity.IamAuditLog;
import com.target.ydbank.iam.mapper.IamAuditLogMapper;
import com.target.ydbank.iam.support.RequestInfo;
import com.target.ydbank.iam.support.Texts;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 认证审计：登录、登出、改密、重置、应急通道均留痕，审计数据只增不改不删。
 * <p>
 * 依据《全局规约》6.6、《安全与认证》7.4。
 */
@Service
public class AuditService {

    /** 认证模块编码 */
    public static final String MODULE_CODE = "IAM";

    private final IamAuditLogMapper auditLogMapper;

    public AuditService(IamAuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    public void record(Long operatorId, String operatorName, String operateType, String targetType,
                       String targetId, String targetName, String remark, RequestInfo requestInfo) {
        IamAuditLog auditLog = new IamAuditLog();
        auditLog.setModuleCode(MODULE_CODE);
        auditLog.setOperatorId(operatorId);
        auditLog.setOperatorName(Texts.truncate(operatorName, 64));
        auditLog.setOperateTime(LocalDateTime.now());
        auditLog.setOperateType(operateType);
        auditLog.setTargetType(Texts.truncate(targetType, 64));
        auditLog.setTargetId(Texts.truncate(targetId, 64));
        auditLog.setTargetName(Texts.truncate(targetName, 255));
        auditLog.setRemark(Texts.truncate(remark, 500));
        auditLog.setTraceId(TraceIdUtil.currentOrCreate());
        auditLog.setIp(requestInfo.ip());
        auditLogMapper.insert(auditLog);
    }
}
