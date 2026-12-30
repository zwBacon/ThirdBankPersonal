package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.TraceIdUtil;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.entity.IamPasswordResetLog;
import com.target.ydbank.iam.mapper.IamPasswordResetLogMapper;
import com.target.ydbank.iam.support.RequestInfo;
import com.target.ydbank.iam.support.Texts;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 密码重置记录：管理员重置、应急通道、首登改密与自助改密均写入 ydbank_iam.iam_password_reset_log。
 * <p>
 * 依据《安全与认证》7.4：不记录密码明文或密文。
 */
@Service
public class PasswordResetLogService {

    /** 管理员重置 */
    public static final String TYPE_ADMIN_RESET = "ADMIN_RESET";

    /** 应急通道 */
    public static final String TYPE_EMERGENCY = "EMERGENCY";

    /** 首登改密 */
    public static final String TYPE_FIRST_LOGIN = "FIRST_LOGIN";

    /** 自助改密 */
    public static final String TYPE_SELF_CHANGE = "SELF_CHANGE";

    private final IamPasswordResetLogMapper passwordResetLogMapper;

    public PasswordResetLogService(IamPasswordResetLogMapper passwordResetLogMapper) {
        this.passwordResetLogMapper = passwordResetLogMapper;
    }

    public void record(Long operatorId, String operatorName, ConfigUserDTO target, String resetType,
                       String remark, RequestInfo requestInfo) {
        IamPasswordResetLog resetLog = new IamPasswordResetLog();
        resetLog.setOperatorId(operatorId);
        resetLog.setOperatorName(Texts.truncate(operatorName, 64));
        resetLog.setTargetUserId(target.getUserId());
        resetLog.setTargetUsername(Texts.truncate(target.getUsername(), 64));
        resetLog.setResetType(resetType);
        resetLog.setResetTime(LocalDateTime.now());
        resetLog.setRemark(Texts.truncate(remark, 500));
        resetLog.setTraceId(TraceIdUtil.currentOrCreate());
        passwordResetLogMapper.insert(resetLog);
    }
}
