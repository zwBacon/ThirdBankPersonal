package com.target.ydbank.iam.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * config-service 用户契约的 Feign 客户端。
 * <p>
 * 契约由配置中心 {@code ConfigUserFeignApi} 定义，内部接口统一挂载 /config/internal 前缀；
 * 服务间只走 Feign 契约，禁止直连配置中心数据库。
 */
@FeignClient(name = "config-service", contextId = "configUserFeignClient", path = "/config/internal/user")
public interface ConfigUserFeignClient {

    /**
     * 按用户名查询登录所需用户信息（含 BCrypt 密码哈希、首登标志、角色与模块范围）。
     */
    @GetMapping("/by-username")
    Result<ConfigUserDTO> getUserByUsername(@RequestParam("username") String username);

    /**
     * 清除首登标志。
     */
    @PostMapping("/{userId}/clear-first-login")
    Result<Void> clearFirstLoginFlag(@PathVariable("userId") Long userId);

    /**
     * 重置密码为初始口令并置首登标志。
     */
    @PostMapping("/{userId}/reset-password")
    Result<Void> resetPassword(@PathVariable("userId") Long userId, @RequestBody PasswordResetCommand command);

    /**
     * 更新密码哈希（首登改密、自助改密）。
     */
    @PutMapping("/{userId}/password")
    Result<Void> updatePassword(@PathVariable("userId") Long userId, @RequestBody PasswordUpdateCommand command);

    /**
     * 查询用户可见菜单树。
     */
    @GetMapping("/{userId}/menu-tree")
    Result<List<ConfigMenuNodeDTO>> getUserMenuTree(@PathVariable("userId") Long userId);

    /**
     * 查询用户权限码集合。
     */
    @GetMapping("/{userId}/permissions")
    Result<List<String>> getUserPermissions(@PathVariable("userId") Long userId);

    /**
     * 查询用户可管理模块范围。
     */
    @GetMapping("/{userId}/module-scopes")
    Result<List<String>> getUserModuleScopes(@PathVariable("userId") Long userId);
}
