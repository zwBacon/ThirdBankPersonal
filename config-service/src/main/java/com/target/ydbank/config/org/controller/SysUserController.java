package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.dto.SysUserQueryDTO;
import com.target.ydbank.config.org.dto.SysUserUpdateDTO;
import com.target.ydbank.config.org.dto.SysUserVO;
import com.target.ydbank.config.org.service.SysUserService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口。
 * <p>
 * 依据《配置中心 · 组织结构》8.5：新增、修改、停用与启用、重置密码、查询、离岗交接检查；
 * 权限仅授予超级管理员与系统管理员，由 {@link Permission} 权限码经网关校验。
 */
@RestController
@RequestMapping("/config/org/user")
@Validated
public class SysUserController {

    /** 所属页面菜单编码：用户管理 */
    private static final String PAGE_CODE = "CONFIG_ORG_USER";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /**
     * 新增用户，非超管仅可新增同机构同部门用户。
     */
    @Permission(code = "CONFIG_ORG_USER_CREATE", name = "用户新增", type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysUserAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysUserService.add(dto, idempotentKey));
    }

    /**
     * 修改用户：基本信息、所属岗位与附加角色。
     */
    @Permission(code = "CONFIG_ORG_USER_UPDATE", name = "用户修改", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{userId}")
    public Result<Void> update(@PathVariable("userId") Long userId,
                               @Valid @RequestBody SysUserUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysUserService.update(userId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用用户。
     */
    @Permission(code = "CONFIG_ORG_USER_ENABLE", name = "用户启用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{userId}/enable")
    public Result<Void> enable(@PathVariable("userId") Long userId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysUserService.enable(userId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用用户：停用即禁止登录，存在在途审批任务时拒绝停用。
     */
    @Permission(code = "CONFIG_ORG_USER_DISABLE", name = "用户停用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{userId}/disable")
    public Result<Void> disable(@PathVariable("userId") Long userId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysUserService.disable(userId, idempotentKey);
        return Result.ok();
    }

    /**
     * 重置密码：只能重置为初始口令并置首登标志。
     */
    @Permission(code = "CONFIG_ORG_USER_RESET_PASSWORD", name = "用户重置密码", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/{userId}/reset-password")
    public Result<Void> resetPassword(@PathVariable("userId") Long userId,
                                      @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                      String idempotentKey) {
        sysUserService.resetPassword(userId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询用户详情。
     */
    @Permission(code = "CONFIG_ORG_USER_QUERY", name = "用户详情查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{userId}")
    public Result<SysUserVO> get(@PathVariable("userId") Long userId) {
        return Result.ok(sysUserService.get(userId));
    }

    /**
     * 分页查询用户列表。
     */
    @Permission(code = "CONFIG_ORG_USER_LIST", name = "用户列表查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<Page<SysUserVO>> page(@Valid SysUserQueryDTO query) {
        return Result.ok(sysUserService.page(query));
    }

    /**
     * 离岗交接检查：查询用户待交接的在途审批任务数。
     */
    @Permission(code = "CONFIG_ORG_USER_HANDOVER_CHECK", name = "用户离岗交接检查", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{userId}/pending-approvals")
    public Result<Long> countPendingApprovalTasks(@PathVariable("userId") Long userId) {
        return Result.ok(sysUserService.countPendingApprovalTasks(userId));
    }
}
