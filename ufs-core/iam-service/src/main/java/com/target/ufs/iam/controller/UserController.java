package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理（机构 / 部门 / 角色绑定）。
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/page")
    public Result<PageResult<CfgVO.UserVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                                 @RequestParam(defaultValue = "10") int pageSize,
                                                 @RequestParam(required = false) String appCode,
                                                 @RequestParam(required = false) Long orgId,
                                                 @RequestParam(required = false) Long deptId,
                                                 @RequestParam(required = false) Long positionId,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) Integer approvalEnabled,
                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(userService.page(pageNum, pageSize, appCode, orgId, deptId,
                positionId, status, approvalEnabled, keyword));
    }

    @GetMapping("/{id}")
    public Result<CfgVO.UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @PostMapping
    public Result<CfgVO.UserVO> create(@Valid @RequestBody CfgRequests.UserSaveRequest request) {
        return Result.ok(userService.create(request));
    }

    @PutMapping("/{id}")
    public Result<CfgVO.UserVO> update(@PathVariable Long id,
                                       @Valid @RequestBody CfgRequests.UserSaveRequest request) {
        return Result.ok(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateStatus(@PathVariable Long id,
                                        @Valid @RequestBody CfgRequests.UserStatusRequest request) {
        userService.updateStatus(id, request.getStatus(), request.getReason());
        return Result.ok(Boolean.TRUE);
    }

    @PutMapping("/{id}/password")
    public Result<Boolean> resetPassword(@PathVariable Long id,
                                         @Valid @RequestBody CfgRequests.PasswordResetRequest request) {
        userService.resetPassword(id, request.getPassword());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/{id}/roles")
    public Result<List<Long>> roles(@PathVariable Long id) {
        return Result.ok(userService.roleIds(id));
    }

    @PutMapping("/{id}/roles")
    public Result<Boolean> saveRoles(@PathVariable Long id,
                                     @RequestBody CfgRequests.UserRolesRequest request) {
        userService.saveRoles(id, request.getRoleIds());
        return Result.ok(Boolean.TRUE);
    }
}
