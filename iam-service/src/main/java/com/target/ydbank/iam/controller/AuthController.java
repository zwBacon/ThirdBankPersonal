package com.target.ydbank.iam.controller;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.dto.CaptchaVO;
import com.target.ydbank.iam.dto.LoginRequest;
import com.target.ydbank.iam.dto.LoginVO;
import com.target.ydbank.iam.dto.LogoutRequest;
import com.target.ydbank.iam.dto.RefreshTokenRequest;
import com.target.ydbank.iam.dto.TokenVO;
import com.target.ydbank.iam.service.AuthService;
import com.target.ydbank.iam.service.CaptchaService;
import com.target.ydbank.iam.support.CurrentUser;
import com.target.ydbank.iam.support.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：验证码、登录、令牌刷新、登出。
 * <p>
 * 网关路由前缀为 /iam；验证码、登录、刷新在网关白名单内，登出需携带 accessToken。
 */
@RestController
@RequestMapping("/iam")
public class AuthController {

    private final CaptchaService captchaService;

    private final AuthService authService;

    public AuthController(CaptchaService captchaService, AuthService authService) {
        this.captchaService = captchaService;
        this.authService = authService;
    }

    /**
     * 获取图形验证码：4 位字母数字，存 Redis，5 分钟过期。
     */
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.ok(captchaService.generate());
    }

    /**
     * 登录：超级管理员免验证码，仍走本接口并完整记录登录信息。
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return Result.ok(authService.login(request,
                RequestContext.requestInfo(httpRequest, request.deviceType())));
    }

    /**
     * 令牌刷新：用 refreshToken 换新 accessToken，旧 refreshToken 立即失效。
     */
    @PostMapping("/refresh")
    public Result<TokenVO> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return Result.ok(authService.refresh(request));
    }

    /**
     * 登出：refreshToken 失效，accessToken 进入黑名单。
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody(required = false) LogoutRequest request, HttpServletRequest httpRequest) {
        CurrentUser currentUser = RequestContext.currentUser(httpRequest);
        authService.logout(request, RequestContext.accessToken(httpRequest), currentUser,
                RequestContext.requestInfo(httpRequest, null));
        return Result.ok();
    }
}
