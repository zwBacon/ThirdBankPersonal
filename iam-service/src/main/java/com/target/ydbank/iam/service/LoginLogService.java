package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.TraceIdUtil;
import com.target.ydbank.iam.entity.IamLoginLog;
import com.target.ydbank.iam.mapper.IamLoginLogMapper;
import com.target.ydbank.iam.support.RequestInfo;
import com.target.ydbank.iam.support.Texts;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 登录日志：每次登录（成功/失败）写入 ydbank_iam.iam_login_log。
 * <p>
 * 依据《安全与认证》7.1：超级管理员登录同样完整记录。
 */
@Service
public class LoginLogService {

    private static final String RESULT_SUCCESS = "SUCCESS";

    private static final String RESULT_FAIL = "FAIL";

    private final IamLoginLogMapper loginLogMapper;

    public LoginLogService(IamLoginLogMapper loginLogMapper) {
        this.loginLogMapper = loginLogMapper;
    }

    public void recordSuccess(Long userId, String username, RequestInfo requestInfo) {
        record(userId, username, RESULT_SUCCESS, null, requestInfo);
    }

    public void recordFailure(Long userId, String username, RequestInfo requestInfo, String failReason) {
        record(userId, username, RESULT_FAIL, failReason, requestInfo);
    }

    private void record(Long userId, String username, String loginResult, String failReason, RequestInfo requestInfo) {
        IamLoginLog loginLog = new IamLoginLog();
        loginLog.setUserId(userId);
        loginLog.setUsername(Texts.truncate(username, 64));
        loginLog.setLoginIp(requestInfo.ip());
        loginLog.setLoginTime(LocalDateTime.now());
        loginLog.setLoginResult(loginResult);
        loginLog.setFailReason(Texts.truncate(failReason, 255));
        loginLog.setDeviceType(requestInfo.deviceType());
        loginLog.setUserAgent(requestInfo.userAgent());
        loginLog.setTraceId(TraceIdUtil.currentOrCreate());
        loginLogMapper.insert(loginLog);
    }
}
