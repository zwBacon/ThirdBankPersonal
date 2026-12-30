package com.target.ydbank.config.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 配置中心提供给 iam-service 的用户契约（服务间内部接口）。
 * <p>
 * 依据《安全与认证》7.1~7.4、《组织结构》8.5、《服务架构》4.3「feign 对外契约」。
 * 本接口只定义契约，实现由 config-service 组织权限模块（org）的控制器提供，本阶段不实现；
 * 内部接口统一挂载 /config/internal 前缀，禁止经网关对外开放。
 */
@RequestMapping("/config/internal/user")
public interface ConfigUserFeignApi {

    /**
     * 按用户名查询登录所需用户信息（含 BCrypt 密码哈希、首登标志、角色与模块范围）。
     *
     * @param username 用户名
     * @return 用户不存在时返回 code=30004
     */
    @GetMapping("/by-username")
    Result<ConfigUserDTO> getUserByUsername(@RequestParam("username") String username);

    /**
     * 清除首登标志，用户完成首登改密后调用。
     */
    @PostMapping("/{userId}/clear-first-login")
    Result<Void> clearFirstLoginFlag(@PathVariable("userId") Long userId);

    /**
     * 重置用户密码为初始口令并置首登标志，管理员重置与应急通道共用。
     */
    @PostMapping("/{userId}/reset-password")
    Result<Void> resetPassword(@PathVariable("userId") Long userId, @RequestBody PasswordResetCommand command);

    /**
     * 更新用户密码哈希（首登改密、自助改密），仅接收 BCrypt 哈希。
     */
    @PutMapping("/{userId}/password")
    Result<Void> updatePassword(@PathVariable("userId") Long userId, @RequestBody PasswordUpdateCommand command);

    /**
     * 查询用户可见菜单树，按「模块 → 菜单 → 页面」组装。
     */
    @GetMapping("/{userId}/menu-tree")
    Result<List<ConfigMenuNodeDTO>> getUserMenuTree(@PathVariable("userId") Long userId);

    /**
     * 查询用户权限码集合，用户最终权限 = 岗位角色权限 ∪ 附加角色权限。
     */
    @GetMapping("/{userId}/permissions")
    Result<List<String>> getUserPermissions(@PathVariable("userId") Long userId);

    /**
     * 查询用户可管理模块范围。
     */
    @GetMapping("/{userId}/module-scopes")
    Result<List<String>> getUserModuleScopes(@PathVariable("userId") Long userId);
}
