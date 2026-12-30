package com.target.ydbank.config.org.controller;

import com.target.ydbank.config.feign.ConfigUserFeignApi;
import com.target.ydbank.config.org.service.SysUserContractService;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配置中心用户契约实现（服务间内部接口，挂载 /config/internal 前缀，禁止经网关对外开放）。
 * <p>
 * 接口路径与字段严格对齐 iam-service 的 {@code ConfigUserFeignClient}。
 */
@RestController
public class ConfigUserInternalController implements ConfigUserFeignApi {

    private final SysUserContractService sysUserContractService;

    public ConfigUserInternalController(SysUserContractService sysUserContractService) {
        this.sysUserContractService = sysUserContractService;
    }

    @Override
    public Result<ConfigUserDTO> getUserByUsername(String username) {
        return Result.ok(sysUserContractService.getUserByUsername(username));
    }

    @Override
    public Result<Void> clearFirstLoginFlag(Long userId) {
        sysUserContractService.clearFirstLoginFlag(userId);
        return Result.ok();
    }

    @Override
    public Result<Void> resetPassword(Long userId, PasswordResetCommand command) {
        sysUserContractService.resetPassword(userId, command);
        return Result.ok();
    }

    @Override
    public Result<Void> updatePassword(Long userId, PasswordUpdateCommand command) {
        sysUserContractService.updatePassword(userId, command);
        return Result.ok();
    }

    @Override
    public Result<List<ConfigMenuNodeDTO>> getUserMenuTree(Long userId) {
        return Result.ok(sysUserContractService.getUserMenuTree(userId));
    }

    @Override
    public Result<List<String>> getUserPermissions(Long userId) {
        return Result.ok(sysUserContractService.getUserPermissions(userId));
    }

    @Override
    public Result<List<String>> getUserModuleScopes(Long userId) {
        return Result.ok(sysUserContractService.getUserModuleScopes(userId));
    }
}
