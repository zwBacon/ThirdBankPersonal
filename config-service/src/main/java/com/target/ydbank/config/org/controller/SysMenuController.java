package com.target.ydbank.config.org.controller;

import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuQueryDTO;
import com.target.ydbank.config.org.dto.SysMenuSortDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;
import com.target.ydbank.config.org.service.SysMenuService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
 * 菜单管理接口。
 * <p>
 * 依据《菜单与权限》9.1：新增、修改、排序、显示隐藏、删除、按模块查看菜单树；
 * 权限码经网关校验，仅超级管理员与系统管理员可操作。
 */
@RestController
@RequestMapping("/config/menu")
@Validated
public class SysMenuController {

    /** 所属页面菜单编码：菜单管理 */
    private static final String PAGE_CODE = "CONFIG_PERM_MENU";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysMenuService sysMenuService;

    public SysMenuController(SysMenuService sysMenuService) {
        this.sysMenuService = sysMenuService;
    }

    /**
     * 新增菜单，未启用功能的菜单可标记建设状态。
     */
    @Permission(code = "CONFIG_MENU_CREATE", name = "菜单新增", type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysMenuAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysMenuService.add(dto, idempotentKey));
    }

    /**
     * 修改菜单，归属模块不可修改。
     */
    @Permission(code = "CONFIG_MENU_UPDATE", name = "菜单修改", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{menuId}")
    public Result<Void> update(@PathVariable("menuId") Long menuId,
                               @Valid @RequestBody SysMenuUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysMenuService.update(menuId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 批量调整同级菜单排序。
     */
    @Permission(code = "CONFIG_MENU_SORT", name = "菜单排序", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/sort")
    public Result<Void> sort(@Valid @RequestBody List<SysMenuSortDTO> items,
                             @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysMenuService.sort(items, idempotentKey);
        return Result.ok();
    }

    /**
     * 显示或隐藏菜单。
     */
    @Permission(code = "CONFIG_MENU_VISIBLE", name = "菜单显示隐藏", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{menuId}/visible")
    public Result<Void> changeVisible(@PathVariable("menuId") Long menuId,
                                      @RequestParam("visible") @Min(0) @Max(1) Integer visible,
                                      @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                      String idempotentKey) {
        sysMenuService.changeVisible(menuId, visible, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除菜单：存在下级菜单或角色引用、权限资源引用时拒绝。
     */
    @Permission(code = "CONFIG_MENU_DELETE", name = "菜单删除", type = PermissionType.DELETE, page = PAGE_CODE)
    @DeleteMapping("/{menuId}")
    public Result<Void> delete(@PathVariable("menuId") Long menuId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysMenuService.delete(menuId, idempotentKey);
        return Result.ok();
    }

    /**
     * 按模块查看菜单树。
     */
    @Permission(code = "CONFIG_MENU_QUERY", name = "菜单树查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/tree")
    public Result<List<SysMenuVO>> tree(@Valid SysMenuQueryDTO query) {
        return Result.ok(sysMenuService.tree(query));
    }
}
