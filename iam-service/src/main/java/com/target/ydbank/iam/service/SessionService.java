package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.entity.IamSession;
import com.target.ydbank.iam.mapper.IamSessionMapper;
import com.target.ydbank.iam.support.RequestInfo;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 会话记录管理：登录建会话、刷新顺延、登出置为已登出。
 */
@Service
public class SessionService {

    private final IamSessionMapper sessionMapper;

    public SessionService(IamSessionMapper sessionMapper) {
        this.sessionMapper = sessionMapper;
    }

    /**
     * 登录成功建立会话。
     *
     * @return 会话 ID
     */
    public Long create(ConfigUserDTO user, String tokenId, RequestInfo requestInfo, long expireAtMillis) {
        IamSession session = new IamSession();
        session.setUserId(user.getUserId());
        session.setUsername(user.getUsername());
        session.setTokenId(tokenId);
        session.setDeviceType(requestInfo.deviceType());
        session.setDeviceInfo(requestInfo.userAgent());
        session.setLoginIp(requestInfo.ip());
        session.setLoginTime(LocalDateTime.now());
        session.setExpireTime(toLocalDateTime(expireAtMillis));
        session.setStatus(IamSession.STATUS_ACTIVE);
        sessionMapper.insert(session);
        return session.getId();
    }

    /**
     * 令牌刷新后更新会话的当前令牌与过期时间。
     */
    public void refresh(Long sessionId, String tokenId, long expireAtMillis) {
        IamSession session = sessionId == null ? null : sessionMapper.selectById(sessionId);
        if (session == null) {
            return;
        }
        session.setTokenId(tokenId);
        session.setExpireTime(toLocalDateTime(expireAtMillis));
        sessionMapper.updateById(session);
    }

    /**
     * 登出结束会话。
     */
    public void logout(Long sessionId) {
        IamSession session = sessionId == null ? null : sessionMapper.selectById(sessionId);
        if (session == null) {
            return;
        }
        session.setStatus(IamSession.STATUS_LOGOUT);
        session.setLogoutTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    private static LocalDateTime toLocalDateTime(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }
}
