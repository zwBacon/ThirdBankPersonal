package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.MenuEntity;
import com.target.ufs.iam.service.AdminGuard;
import com.target.ufs.iam.service.MenuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜单管理（菜单主体由启动扫描生成）。
 */
@RestController
@RequestMapping("/menus")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;
    private final AdminGuard adminGuard;

    @GetMapping
    public Result<List<MenuEntity>> list(@RequestParam(required = false) String appCode) {
        return Result.ok(menuService.list(appCode));
    }

    @GetMapping("/tree")
    public Result<List<MenuEntity>> tree(@RequestParam(required = false) String appCode) {
        return Result.ok(menuService.tree(appCode));
    }

    @GetMapping("/page")
    public Result<PageResult<MenuEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                               @RequestParam(defaultValue = "10") int pageSize,
                                               @RequestParam(required = false) String appCode,
                                               @RequestParam(required = false) String keyword) {
        return Result.ok(menuService.page(pageNum, pageSize, appCode, keyword));
    }

    @PutMapping("/{id}")
    public Result<MenuEntity> update(@PathVariable Long id,
                                     @RequestHeader(value = "Authorization", required = false) String authorization,
                                     @Valid @RequestBody CfgRequests.MenuUpdateRequest request) {
        adminGuard.requireAdmin(authorization);
        return Result.ok(menuService.update(id, request));
    }
}
