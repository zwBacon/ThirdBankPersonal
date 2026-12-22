package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口（网关 /api/iam/auth/**）。
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 直接登录：取初始化超级管理员（联调按钮，后续删除） */
    @PostMapping("/direct-login")
    public Result<CfgVO.LoginVO> directLogin() {
        return Result.ok(authService.directLogin());
    }

    @PostMapping("/login")
    public Result<CfgVO.LoginVO> login(@Valid @RequestBody CfgRequests.LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @GetMapping("/me")
    public Result<CfgVO.LoginVO> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.ok(authService.me(authorization));
    }

    @PostMapping("/logout")
    public Result<Boolean> logout() {
        return Result.ok(Boolean.TRUE);
    }
}
