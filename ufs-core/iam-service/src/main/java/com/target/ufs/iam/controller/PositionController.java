package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.PositionEntity;
import com.target.ufs.iam.service.PositionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/positions")
@RequiredArgsConstructor
public class PositionController {

    private final PositionService positionService;

    @GetMapping
    public Result<List<PositionEntity>> list(@RequestParam(required = false) Long deptId,
                                             @RequestParam(required = false) Long orgId,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) Integer approvalEnabled) {
        return Result.ok(positionService.list(deptId, orgId, status, approvalEnabled));
    }

    @GetMapping("/page")
    public Result<PageResult<PositionEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                                   @RequestParam(defaultValue = "10") int pageSize,
                                                   @RequestParam(required = false) Long deptId,
                                                   @RequestParam(required = false) Long orgId,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) Integer approvalEnabled,
                                                   @RequestParam(required = false) String keyword) {
        return Result.ok(positionService.page(pageNum, pageSize, deptId, orgId, status, approvalEnabled, keyword));
    }

    @PostMapping
    public Result<PositionEntity> create(@Valid @RequestBody CfgRequests.PositionSaveRequest request) {
        return Result.ok(positionService.create(request));
    }

    @PutMapping("/{id}")
    public Result<PositionEntity> update(@PathVariable Long id,
                                         @Valid @RequestBody CfgRequests.PositionSaveRequest request) {
        return Result.ok(positionService.update(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateStatus(@PathVariable Long id, @RequestParam String status) {
        positionService.updateStatus(id, status);
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        positionService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/{id}/roles")
    public Result<List<Long>> roles(@PathVariable Long id) {
        return Result.ok(positionService.roleIds(id));
    }

    @PutMapping("/{id}/roles")
    public Result<Boolean> saveRoles(@PathVariable Long id,
                                     @RequestBody CfgRequests.PositionRolesRequest request) {
        positionService.saveRoles(id, request.getRoleIds());
        return Result.ok(Boolean.TRUE);
    }
}
