package com.target.ydbank.iam.service;

import com.target.ydbank.iam.config.IamProperties;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.dto.ChangePasswordRequest;
import com.target.ydbank.iam.dto.EmergencyResetRequest;
import com.target.ydbank.iam.dto.PasswordResetRequest;
import com.target.ydbank.iam.support.CurrentUser;
import com.target.ydbank.iam.support.PasswordPolicy;
import com.target.ydbank.iam.support.RequestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 密码管理：首登改密、自助改密、管理员重置与应急通道。
 * <p>
 * 依据《安全与认证》7.2、7.4：
 * 密码策略校验后仅传递 BCrypt 哈希；管理员只能重置为初始口令并置首登标志；
 * 应急通道由系统管理员将超级管理员重置为初始口令，全程审计并告警。
 */
@Service
public class PasswordService {

    private static final Logger log = LoggerFactory.getLogger(PasswordService.class);

    private static final String STATUS_ENABLED = "ENABLED";

    /** 系统管理员角色编码 */
    private static final String SYSTEM_ADMIN_ROLE = "SYSTEM_ADMIN";

    private final ConfigUserService configUserService;

    private final PasswordEncoder passwordEncoder;

    private final TokenService tokenService;

    private final AuditService auditService;

    private final PasswordResetLogService passwordResetLogService;

    private final IamProperties iamProperties;

    public PasswordService(ConfigUserService configUserService, PasswordEncoder passwordEncoder,
                           TokenService tokenService, AuditService auditService,
                           PasswordResetLogService passwordResetLogService, IamProperties iamProperties) {
        this.configUserService = configUserService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.auditService = auditService;
        this.passwordResetLogService = passwordResetLogService;
        this.iamProperties = iamProperties;
    }

    /**
     * 首登改密 / 自助改密：校验原密码与密码策略，成功后清除首登标志并留痕。
     */
    public void changePassword(ChangePasswordRequest request, CurrentUser currentUser,
                               String accessToken, RequestInfo requestInfo) {
        ConfigUserDTO user = configUserService.getUserByUsername(request.username().trim());
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        if (!currentUser.userId().equals(user.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (!STATUS_ENABLED.equalsIgnoreCase(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!StringUtils.hasText(user.getPasswordHash())
                || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.PASSWORD_INCORRECT);
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BizException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }
        PasswordPolicy.validate(user.getUsername(), request.newPassword());

        boolean firstLogin = Boolean.TRUE.equals(user.getFirstLogin());
        configUserService.updatePassword(user.getUserId(), passwordEncoder.encode(request.newPassword()));
        configUserService.clearFirstLoginFlag(user.getUserId());
        passwordResetLogService.record(user.getUserId(), user.getRealName(), user,
                firstLogin ? PasswordResetLogService.TYPE_FIRST_LOGIN : PasswordResetLogService.TYPE_SELF_CHANGE,
                firstLogin ? "首登改密" : "自助改密", requestInfo);
        // 改密后当前令牌立即失效，须重新登录
        tokenService.blacklist(accessToken);
        auditService.record(user.getUserId(), user.getRealName(), "CHANGE_PASSWORD", "sys_user",
                String.valueOf(user.getUserId()), user.getUsername(),
                firstLogin ? "首登改密" : "自助改密", requestInfo);
    }

    /**
     * 管理员重置密码：只可重置为初始口令并置首登标志，不可查询密码。
     */
    public void resetPassword(PasswordResetRequest request, CurrentUser caller, RequestInfo requestInfo) {
        requireAdministrator(caller);
        ConfigUserDTO target = requireTarget(request.targetUsername());
        if (Boolean.TRUE.equals(target.getSuperAdmin())) {
            // 超级管理员密码仅可通过应急通道重置
            throw new BizException(ErrorCode.GRANT_DENIED);
        }
        configUserService.resetPassword(target.getUserId(), initialPassword());
        passwordResetLogService.record(caller.userId(), null, target,
                PasswordResetLogService.TYPE_ADMIN_RESET, request.remark(), requestInfo);
        auditService.record(caller.userId(), null, "RESET_PASSWORD", "sys_user",
                String.valueOf(target.getUserId()), target.getUsername(), request.remark(), requestInfo);
    }

    /**
     * 应急通道：超级管理员账号不可用时，由系统管理员重置为初始口令并置首登标志，全程审计并告警。
     */
    public void emergencyReset(EmergencyResetRequest request, CurrentUser caller, RequestInfo requestInfo) {
        if (!SYSTEM_ADMIN_ROLE.equals(caller.roleCode()) || caller.superAdmin()) {
            throw new BizException(ErrorCode.GRANT_DENIED);
        }
        ConfigUserDTO target = requireTarget(request.targetUsername());
        if (!Boolean.TRUE.equals(target.getSuperAdmin())) {
            throw new BizException(ErrorCode.GRANT_DENIED);
        }
        log.error("【应急通道告警】系统管理员重置超级管理员密码 operatorId={} targetUserId={} targetUsername={} reason={} ip={}",
                caller.userId(), target.getUserId(), target.getUsername(), request.reason(), requestInfo.ip());
        configUserService.resetPassword(target.getUserId(), initialPassword());
        passwordResetLogService.record(caller.userId(), null, target,
                PasswordResetLogService.TYPE_EMERGENCY, request.reason(), requestInfo);
        auditService.record(caller.userId(), null, "EMERGENCY_RESET", "sys_user",
                String.valueOf(target.getUserId()), target.getUsername(), request.reason(), requestInfo);
    }

    /**
     * 重置密码操作限定超级管理员与系统管理员。
     */
    private static void requireAdministrator(CurrentUser caller) {
        if (!caller.superAdmin() && !SYSTEM_ADMIN_ROLE.equals(caller.roleCode())) {
            throw new BizException(ErrorCode.GRANT_DENIED);
        }
    }

    private ConfigUserDTO requireTarget(String targetUsername) {
        ConfigUserDTO target = configUserService.getUserByUsername(targetUsername.trim());
        if (target == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return target;
    }

    private String initialPassword() {
        String initialPassword = iamProperties.getInitialPassword();
        if (!StringUtils.hasText(initialPassword)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, new IllegalStateException("未配置初始口令 ydbank.iam.initial-password"));
        }
        return initialPassword;
    }
}
