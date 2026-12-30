package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysPermissionGroupVO;
import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleDetailVO;
import com.target.ydbank.config.org.dto.SysRoleGrantDTO;
import com.target.ydbank.config.org.dto.SysRoleQueryDTO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.dto.SysRoleVO;
import com.target.ydbank.config.org.service.SysRoleService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口。
 * <p>
 * 依据《配置中心 · 组织结构》8.4：新增、修改、停用、删除、授权、查询；
 * 权限仅授予超级管理员与系统管理员，由 {@link Permission} 权限码经网关校验。
 */
@RestController
@RequestMapping("/config/org/role")
@Validated
public class SysRoleController {

    /** 所属页面菜单编码：角色管理 */
    private static final String PAGE_CODE = "CONFIG_ORG_ROLE";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    /**
     * 新增角色。
     */
    @Permission(code = "CONFIG_ORG_ROLE_CREATE", name = "角色新增", type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysRoleAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysRoleService.add(dto, idempotentKey));
    }

    /**
     * 修改角色，角色编码不可修改。
     */
    @Permission(code = "CONFIG_ORG_ROLE_UPDATE", name = "角色修改", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{roleId}")
    public Result<Void> update(@PathVariable("roleId") Long roleId,
                               @Valid @RequestBody SysRoleUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysRoleService.update(roleId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除角色，被岗位或用户引用时仅可停用。
     */
    @Permission(code = "CONFIG_ORG_ROLE_DELETE", name = "角色删除", type = PermissionType.DELETE, page = PAGE_CODE)
    @DeleteMapping("/{roleId}")
    public Result<Void> delete(@PathVariable("roleId") Long roleId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysRoleService.delete(roleId, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用角色。
     */
    @Permission(code = "CONFIG_ORG_ROLE_ENABLE", name = "角色启用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{roleId}/enable")
    public Result<Void> enable(@PathVariable("roleId") Long roleId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysRoleService.enable(roleId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用角色，关联用户立即失去该角色权限。
     */
    @Permission(code = "CONFIG_ORG_ROLE_DISABLE", name = "角色停用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{roleId}/disable")
    public Result<Void> disable(@PathVariable("roleId") Long roleId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysRoleService.disable(roleId, idempotentKey);
        return Result.ok();
    }

    /**
     * 授权：页面可见、接口权限、模块范围三部分整体提交。
     */
    @Permission(code = "CONFIG_ORG_ROLE_GRANT", name = "角色授权", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{roleId}/grant")
    public Result<Void> grant(@PathVariable("roleId") Long roleId,
                              @Valid @RequestBody SysRoleGrantDTO dto,
                              @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysRoleService.grant(roleId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询角色详情，含页面可见、接口权限与模块范围。
     */
    @Permission(code = "CONFIG_ORG_ROLE_QUERY", name = "角色详情查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{roleId}")
    public Result<SysRoleDetailVO> getDetail(@PathVariable("roleId") Long roleId) {
        return Result.ok(sysRoleService.getDetail(roleId));
    }

    /**
     * 分页查询角色列表。
     */
    @Permission(code = "CONFIG_ORG_ROLE_LIST", name = "角色列表查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<Page<SysRoleVO>> page(@Valid SysRoleQueryDTO query) {
        return Result.ok(sysRoleService.page(query));
    }

    /**
     * 查询权限码清单，按所属页面分组展示，供授权界面勾选。
     */
    @Permission(code = "CONFIG_ORG_ROLE_PERMISSION_OPTIONS", name = "权限码清单查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/permission-options")
    public Result<List<SysPermissionGroupVO>> listPermissionOptions(
            @RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(sysRoleService.listPermissionOptions(moduleCode));
    }
}
