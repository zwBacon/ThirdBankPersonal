package com.target.ydbank.iam.controller;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.dto.ChangePasswordRequest;
import com.target.ydbank.iam.dto.EmergencyResetRequest;
import com.target.ydbank.iam.dto.PasswordResetRequest;
import com.target.ydbank.iam.service.PasswordService;
import com.target.ydbank.iam.support.CurrentUser;
import com.target.ydbank.iam.support.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 密码接口：首登改密 / 自助改密、管理员重置、应急通道。
 * <p>
 * 调用者身份取自网关签发的上下文请求头，禁止信任前端传入的 userId。
 */
@RestController
@RequestMapping("/iam")
public class PasswordController {

    private final PasswordService passwordService;

    public PasswordController(PasswordService passwordService) {
        this.passwordService = passwordService;
    }

    /**
     * 首次登录改密：原密码 + 新密码 + 确认密码，成功后清除首登标志。
     */
    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                       HttpServletRequest httpRequest) {
        CurrentUser currentUser = RequestContext.currentUser(httpRequest);
        passwordService.changePassword(request, currentUser, RequestContext.accessToken(httpRequest),
                RequestContext.requestInfo(httpRequest, null));
        return Result.ok();
    }

    /**
     * 管理员重置密码：只可重置为初始口令并置首登标志。
     */
    @PostMapping("/password/reset")
    public Result<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request,
                                      HttpServletRequest httpRequest) {
        CurrentUser caller = RequestContext.currentUser(httpRequest);
        passwordService.resetPassword(request, caller, RequestContext.requestInfo(httpRequest, null));
        return Result.ok();
    }

    /**
     * 应急通道：系统管理员将超级管理员重置为初始口令并置首登标志，全程审计并告警。
     */
    @PostMapping("/password/emergency-reset")
    public Result<Void> emergencyReset(@Valid @RequestBody EmergencyResetRequest request,
                                       HttpServletRequest httpRequest) {
        CurrentUser caller = RequestContext.currentUser(httpRequest);
        passwordService.emergencyReset(request, caller, RequestContext.requestInfo(httpRequest, null));
        return Result.ok();
    }
}
