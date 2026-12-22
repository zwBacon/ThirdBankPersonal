package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.service.OrgService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orgs")
@RequiredArgsConstructor
public class OrgController {

    private final OrgService orgService;

    @GetMapping
    public Result<List<OrgEntity>> list(@RequestParam(required = false) String appCode,
                                        @RequestParam(required = false) String orgType,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Integer approvalEnabled) {
        return Result.ok(orgService.list(appCode, orgType, status, approvalEnabled));
    }

    @GetMapping("/page")
    public Result<PageResult<OrgEntity>> page(@RequestParam(defaultValue = "1") int pageNum,
                                              @RequestParam(defaultValue = "10") int pageSize,
                                              @RequestParam(required = false) String appCode,
                                              @RequestParam(required = false) String orgType,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) Integer approvalEnabled,
                                              @RequestParam(required = false) String keyword) {
        return Result.ok(orgService.page(pageNum, pageSize, appCode, orgType, status, approvalEnabled, keyword));
    }

    @PostMapping
    public Result<OrgEntity> create(@Valid @RequestBody CfgRequests.OrgSaveRequest request) {
        return Result.ok(orgService.create(request));
    }

    @PutMapping("/{id}")
    public Result<OrgEntity> update(@PathVariable Long id,
                                    @Valid @RequestBody CfgRequests.OrgSaveRequest request) {
        return Result.ok(orgService.update(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateStatus(@PathVariable Long id, @RequestParam String status) {
        orgService.updateStatus(id, status);
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        orgService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
