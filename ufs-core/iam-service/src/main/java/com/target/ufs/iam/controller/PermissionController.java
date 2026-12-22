package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.PermissionEntity;
import com.target.ufs.iam.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 权限管理（页面组件 / 按钮 / API 扫描结果）。
 */
@RestController
@RequestMapping("/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping
    public Result<List<PermissionEntity>> list(@RequestParam(required = false) String appCode,
                                               @RequestParam(required = false) String permissionType) {
        return Result.ok(permissionService.list(appCode, permissionType));
    }

    @GetMapping("/tree")
    public Result<List<PermissionEntity>> tree(@RequestParam(required = false) String appCode) {
        return Result.ok(permissionService.tree(appCode));
    }

    @GetMapping("/page")
    public Result<PageResult<PermissionEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                                     @RequestParam(defaultValue = "10") int pageSize,
                                                     @RequestParam(required = false) String appCode,
                                                     @RequestParam(required = false) String permissionType,
                                                     @RequestParam(required = false) String keyword) {
        return Result.ok(permissionService.page(pageNum, pageSize, appCode, permissionType, keyword));
    }

    @PutMapping("/{id}")
    public Result<PermissionEntity> update(@PathVariable Long id,
                                           @Valid @RequestBody CfgRequests.PermissionUpdateRequest request) {
        return Result.ok(permissionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        permissionService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
