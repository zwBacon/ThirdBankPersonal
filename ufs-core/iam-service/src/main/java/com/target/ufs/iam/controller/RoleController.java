package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.RoleEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理（绑定权限与成员）。
 */
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    public Result<List<RoleEntity>> list(@RequestParam(required = false) String appCode,
                                         @RequestParam(required = false) String roleCategory,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) Integer approvalEnabled) {
        return Result.ok(roleService.list(appCode, roleCategory, status, approvalEnabled));
    }

    @GetMapping("/page")
    public Result<PageResult<RoleEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                               @RequestParam(defaultValue = "10") int pageSize,
                                               @RequestParam(required = false) String appCode,
                                               @RequestParam(required = false) String roleCategory,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) Integer approvalEnabled,
                                               @RequestParam(required = false) String keyword) {
        return Result.ok(roleService.page(pageNum, pageSize, appCode, roleCategory,
                status, approvalEnabled, keyword));
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateStatus(@PathVariable Long id, @RequestParam String status) {
        roleService.updateStatus(id, status);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping
    public Result<RoleEntity> create(@Valid @RequestBody CfgRequests.RoleSaveRequest request) {
        return Result.ok(roleService.create(request));
    }

    @PutMapping("/{id}")
    public Result<RoleEntity> update(@PathVariable Long id,
                                     @Valid @RequestBody CfgRequests.RoleSaveRequest request) {
        return Result.ok(roleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/{id}/permissions")
    public Result<List<Long>> permissions(@PathVariable Long id) {
        return Result.ok(roleService.permissionIds(id));
    }

    @PutMapping("/{id}/permissions")
    public Result<Boolean> savePermissions(@PathVariable Long id,
                                           @RequestBody CfgRequests.RolePermissionRequest request) {
        roleService.savePermissions(id, request.getPermissionIds());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/{id}/members")
    public Result<PageResult<UserEntity>> members(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(roleService.memberPage(id, pageNum, pageSize));
    }
}
