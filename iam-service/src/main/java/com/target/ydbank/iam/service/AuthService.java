package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.dto.LoginRequest;
import com.target.ydbank.iam.dto.LoginVO;
import com.target.ydbank.iam.dto.LogoutRequest;
import com.target.ydbank.iam.dto.MenuNodeVO;
import com.target.ydbank.iam.dto.RefreshTokenRequest;
import com.target.ydbank.iam.dto.TokenVO;
import com.target.ydbank.iam.dto.UserInfoVO;
import com.target.ydbank.iam.support.CurrentUser;
import com.target.ydbank.iam.support.JwtTokenProvider;
import com.target.ydbank.iam.support.RequestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 登录与令牌编排。
 * <p>
 * 依据《安全与认证》7.1、7.3：
 * 校验验证码 → BCrypt 比对密码 → 首登签发受限令牌 / 非首登签发 accessToken 与 refreshToken；
 * 超级管理员按 {@code superAdmin} 标志免验证码，并跳过首登受限令牌，直接签发完整令牌；
 * 每次登录成功或失败均写登录日志。
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final String TOKEN_TYPE = "Bearer";

    private static final String STATUS_ENABLED = "ENABLED";

    private static final String OPERATE_LOGIN = "LOGIN";

    private static final String OPERATE_LOGOUT = "LOGOUT";

    private final ConfigUserService configUserService;

    private final CaptchaService captchaService;

    private final LoginAttemptService loginAttemptService;

    private final TokenService tokenService;

    private final SessionService sessionService;

    private final LoginLogService loginLogService;

    private final AuditService auditService;

    private final PasswordEncoder passwordEncoder;

    public AuthService(ConfigUserService configUserService, CaptchaService captchaService,
                       LoginAttemptService loginAttemptService, TokenService tokenService,
                       SessionService sessionService, LoginLogService loginLogService,
                       AuditService auditService, PasswordEncoder passwordEncoder) {
        this.configUserService = configUserService;
        this.captchaService = captchaService;
        this.loginAttemptService = loginAttemptService;
        this.tokenService = tokenService;
        this.sessionService = sessionService;
        this.loginLogService = loginLogService;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 登录。
     */
    public LoginVO login(LoginRequest request, RequestInfo requestInfo) {
        String username = request.username().trim();
        loginAttemptService.ensureNotLocked(username);

        // 超级管理员免验证码：先取用户属性判定，再决定是否校验验证码；其余流程不变
        ConfigUserDTO user = configUserService.getUserByUsername(username);
        boolean superAdmin = user != null && Boolean.TRUE.equals(user.getSuperAdmin());
        if (!superAdmin) {
            try {
                captchaService.validate(request.captchaKey(), request.captchaCode());
            } catch (BizException ex) {
                loginLogService.recordFailure(user == null ? null : user.getUserId(), username, requestInfo, "验证码错误");
                throw ex;
            }
        }

        if (user == null) {
            loginAttemptService.onFailure(username);
            loginLogService.recordFailure(null, username, requestInfo, "用户不存在");
            throw new BizException(ErrorCode.PASSWORD_INCORRECT);
        }
        if (!STATUS_ENABLED.equalsIgnoreCase(user.getStatus())) {
            loginLogService.recordFailure(user.getUserId(), username, requestInfo, "账号停用");
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        log.info("用户信息：user.getPasswordHash：{},user.getPasswordHash()：{},request.password()：{}",
        user.getPasswordHash(), user.getPasswordHash(), request.password());
        if (!StringUtils.hasText(user.getPasswordHash())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            long failures = loginAttemptService.onFailure(username);
            log.warn("登录密码错误 username={} 连续失败次数={}", username, failures);
            loginLogService.recordFailure(user.getUserId(), username, requestInfo, "密码错误");
            if (loginAttemptService.isLocked(username)) {
                throw new BizException(ErrorCode.ACCOUNT_LOCKED);
            }
            throw new BizException(ErrorCode.PASSWORD_INCORRECT);
        }

        loginAttemptService.onSuccess(username);
        // 超管无论 first_login_flag 取值，一律签发完整令牌，不进入受限改密流程；不改写该标志
        LoginVO loginVO = Boolean.TRUE.equals(user.getFirstLogin()) && !superAdmin
                ? issueRestricted(user, requestInfo)
                : issueFull(user, requestInfo);
        loginLogService.recordSuccess(user.getUserId(), username, requestInfo);
        auditService.record(user.getUserId(), user.getRealName(), OPERATE_LOGIN, "sys_user",
                String.valueOf(user.getUserId()), user.getUsername(), "登录成功", requestInfo);
        return loginVO;
    }

    /**
     * 令牌刷新：旧 refreshToken 立即失效，并按最新授权重新签发令牌。
     */
    public TokenVO refresh(RefreshTokenRequest request) {
        TokenService.RefreshRecord record = tokenService.consumeRefreshToken(request.refreshToken());
        if (record == null || !StringUtils.hasText(record.username())) {
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        ConfigUserDTO user = configUserService.getUserByUsername(record.username());
        if (user == null) {
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        if (!STATUS_ENABLED.equalsIgnoreCase(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (Boolean.TRUE.equals(user.getFirstLogin()) && !Boolean.TRUE.equals(user.getSuperAdmin())) {
            throw new BizException(ErrorCode.FIRST_LOGIN_REQUIRED);
        }
        JwtTokenProvider.IssuedToken issuedToken = tokenService.issueAccessToken(user, false);
        String refreshToken = tokenService.issueRefreshToken(user.getUserId(), user.getUsername(), record.sessionId());
        sessionService.refresh(record.sessionId(), issuedToken.tokenId(), refreshExpireAt());
        return new TokenVO(issuedToken.token(), refreshToken, TOKEN_TYPE,
                issuedToken.expiresIn(), tokenService.refreshTokenTtlSeconds());
    }

    /**
     * 登出：refreshToken 从 Redis 删除，accessToken 写入黑名单。
     */
    public void logout(LogoutRequest request, String accessToken, CurrentUser currentUser, RequestInfo requestInfo) {
        Long sessionId = null;
        if (request != null && StringUtils.hasText(request.refreshToken())) {
            TokenService.RefreshRecord record = tokenService.consumeRefreshToken(request.refreshToken());
            sessionId = record == null ? null : record.sessionId();
        }
        tokenService.blacklist(accessToken);
        sessionService.logout(sessionId);
        auditService.record(currentUser.userId(), null, OPERATE_LOGOUT, "iam_session",
                sessionId == null ? null : String.valueOf(sessionId), null, "登出", requestInfo);
    }

    /**
     * 首登：签发受限令牌，仅可访问 /iam/change-password，不签发 refreshToken 与菜单权限。
     */
    private LoginVO issueRestricted(ConfigUserDTO user, RequestInfo requestInfo) {
        JwtTokenProvider.IssuedToken issuedToken = tokenService.issueAccessToken(user, true);
        sessionService.create(user, issuedToken.tokenId(), requestInfo, issuedToken.expireAt());
        return new LoginVO(issuedToken.token(), null, TOKEN_TYPE, issuedToken.expiresIn(), 0L,
                true, true, UserInfoVO.from(user), safeList(user.getRoleCodes()),
                List.of(), List.of(), safeList(user.getModuleScopes()));
    }

    /**
     * 非首登：签发 accessToken + refreshToken，返回角色、菜单树、权限码与模块范围。
     */
    private LoginVO issueFull(ConfigUserDTO user, RequestInfo requestInfo) {
        // 先取授权要素，配置中心不可用时直接失败，避免留下无效会话
        List<MenuNodeVO> menus = configUserService.getUserMenuTree(user.getUserId()).stream()
                .map(MenuNodeVO::from)
                .toList();
        List<String> permissions = configUserService.getUserPermissions(user.getUserId());
        JwtTokenProvider.IssuedToken issuedToken = tokenService.issueAccessToken(user, false);
        Long sessionId = sessionService.create(user, issuedToken.tokenId(), requestInfo, refreshExpireAt());
        String refreshToken = tokenService.issueRefreshToken(user.getUserId(), user.getUsername(), sessionId);
        return new LoginVO(issuedToken.token(), refreshToken, TOKEN_TYPE, issuedToken.expiresIn(),
                tokenService.refreshTokenTtlSeconds(), false, false, UserInfoVO.from(user),
                safeList(user.getRoleCodes()), menus, permissions, safeList(user.getModuleScopes()));
    }

    private long refreshExpireAt() {
        return System.currentTimeMillis() + tokenService.refreshTokenTtlSeconds() * 1000L;
    }

    private static List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }
}
