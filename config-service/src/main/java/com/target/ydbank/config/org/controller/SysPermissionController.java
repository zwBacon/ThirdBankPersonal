package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysPermissionQueryDTO;
import com.target.ydbank.config.org.dto.SysPermissionRoleVO;
import com.target.ydbank.config.org.dto.SysPermissionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPermissionVO;
import com.target.ydbank.config.org.service.SysPermissionService;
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

import java.util.List;

/**
 * 权限管理接口。
 * <p>
 * 依据《菜单与权限》9.2：查询、编辑名称与分组、启用与停用、查看引用角色；
 * 权限资源只能由启动扫描注册，不提供手工新增接口（R-012）。
 */
@RestController
@RequestMapping("/config/permission")
@Validated
public class SysPermissionController {

    /** 所属页面菜单编码：权限管理 */
    private static final String PAGE_CODE = "CONFIG_PERM_PERMISSION";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysPermissionService sysPermissionService;

    public SysPermissionController(SysPermissionService sysPermissionService) {
        this.sysPermissionService = sysPermissionService;
    }

    /**
     * 分页查询权限资源。
     */
    @Permission(code = "CONFIG_PERM_LIST", name = "权限资源列表查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<Page<SysPermissionVO>> page(@Valid SysPermissionQueryDTO query) {
        return Result.ok(sysPermissionService.page(query));
    }

    /**
     * 编辑权限名称与分组，权限码不可修改。
     */
    @Permission(code = "CONFIG_PERM_UPDATE", name = "权限资源编辑", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{permissionId}")
    public Result<Void> update(@PathVariable("permissionId") Long permissionId,
                               @Valid @RequestBody SysPermissionUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPermissionService.update(permissionId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用权限资源。
     */
    @Permission(code = "CONFIG_PERM_ENABLE", name = "权限资源启用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{permissionId}/enable")
    public Result<Void> enable(@PathVariable("permissionId") Long permissionId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPermissionService.enable(permissionId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用权限资源：网关拦截该权限码的调用并返回 423。
     */
    @Permission(code = "CONFIG_PERM_DISABLE", name = "权限资源停用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{permissionId}/disable")
    public Result<Void> disable(@PathVariable("permissionId") Long permissionId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        sysPermissionService.disable(permissionId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查看引用该权限资源的角色。
     */
    @Permission(code = "CONFIG_PERM_ROLE_REF", name = "权限资源引用角色查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{permissionId}/roles")
    public Result<List<SysPermissionRoleVO>> references(@PathVariable("permissionId") Long permissionId) {
        return Result.ok(sysPermissionService.references(permissionId));
    }
}
