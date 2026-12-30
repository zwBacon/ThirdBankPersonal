package com.target.ydbank.iam.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import com.target.ydbank.iam.feign.ConfigUserFeignClient;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Supplier;

/**
 * 配置中心用户契约的调用适配层：统一拆包 {@link Result}、区分「用户不存在」与调用失败。
 * <p>
 * 配置中心不可用时按系统内部错误处理，认证流程不放行。
 */
@Service
public class ConfigUserService {

    private static final Logger log = LoggerFactory.getLogger(ConfigUserService.class);

    private final ConfigUserFeignClient configUserFeignClient;

    public ConfigUserService(ConfigUserFeignClient configUserFeignClient) {
        this.configUserFeignClient = configUserFeignClient;
    }

    /**
     * 按用户名查询用户，用户不存在返回 null。
     */
    public ConfigUserDTO getUserByUsername(String username) {
        Result<ConfigUserDTO> result = call(() -> configUserFeignClient.getUserByUsername(username));
        if (result.getCode() == ErrorCode.USER_NOT_FOUND.getCode()) {
            return null;
        }
        return unwrap(result);
    }

    public void clearFirstLoginFlag(Long userId) {
        unwrap(call(() -> configUserFeignClient.clearFirstLoginFlag(userId)));
    }

    public void resetPassword(Long userId, String initialPassword) {
        unwrap(call(() -> configUserFeignClient.resetPassword(userId, new PasswordResetCommand(initialPassword))));
    }

    public void updatePassword(Long userId, String passwordHash) {
        unwrap(call(() -> configUserFeignClient.updatePassword(userId, new PasswordUpdateCommand(passwordHash))));
    }

    public List<ConfigMenuNodeDTO> getUserMenuTree(Long userId) {
        List<ConfigMenuNodeDTO> menus = unwrap(call(() -> configUserFeignClient.getUserMenuTree(userId)));
        return menus == null ? List.of() : menus;
    }

    public List<String> getUserPermissions(Long userId) {
        List<String> permissions = unwrap(call(() -> configUserFeignClient.getUserPermissions(userId)));
        return permissions == null ? List.of() : permissions;
    }

    public List<String> getUserModuleScopes(Long userId) {
        List<String> moduleScopes = unwrap(call(() -> configUserFeignClient.getUserModuleScopes(userId)));
        return moduleScopes == null ? List.of() : moduleScopes;
    }

    private static <T> Result<T> call(Supplier<Result<T>> remoteCall) {
        try {
            Result<T> result = remoteCall.get();
            if (result == null) {
                throw new BizException(ErrorCode.SYSTEM_ERROR);
            }
            return result;
        } catch (FeignException ex) {
            log.error("调用配置中心用户契约失败 status={}", ex.status(), ex);
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
    }

    private static <T> T unwrap(Result<T> result) {
        if (!result.isSuccess()) {
            log.error("配置中心用户契约返回失败 code={} msg={}", result.getCode(), result.getMsg());
            throw new BizException(ErrorCode.SYSTEM_ERROR);
        }
        return result.getData();
    }
}
