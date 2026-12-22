package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.DeptEntity;
import com.target.ufs.iam.service.DeptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/depts")
@RequiredArgsConstructor
public class DeptController {

    private final DeptService deptService;

    @GetMapping
    public Result<List<DeptEntity>> list(@RequestParam(required = false) String appCode,
                                         @RequestParam(required = false) Long orgId,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) Integer approvalEnabled) {
        return Result.ok(deptService.list(appCode, orgId, status, approvalEnabled));
    }

    @GetMapping("/page")
    public Result<PageResult<DeptEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                               @RequestParam(defaultValue = "10") int pageSize,
                                               @RequestParam(required = false) String appCode,
                                               @RequestParam(required = false) Long orgId,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) Integer approvalEnabled,
                                               @RequestParam(required = false) String keyword) {
        return Result.ok(deptService.page(pageNum, pageSize, appCode, orgId, status, approvalEnabled, keyword));
    }

    @PostMapping
    public Result<DeptEntity> create(@Valid @RequestBody CfgRequests.DeptSaveRequest request) {
        return Result.ok(deptService.create(request));
    }

    @PutMapping("/{id}")
    public Result<DeptEntity> update(@PathVariable Long id,
                                     @Valid @RequestBody CfgRequests.DeptSaveRequest request) {
        return Result.ok(deptService.update(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateStatus(@PathVariable Long id, @RequestParam String status) {
        deptService.updateStatus(id, status);
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        deptService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
