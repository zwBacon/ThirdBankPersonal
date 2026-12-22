package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.AppEntity;
import com.target.ufs.iam.service.AdminGuard;
import com.target.ufs.iam.service.AppService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 业务中心注册表。
 */
@RestController
@RequestMapping("/apps")
@RequiredArgsConstructor
public class AppController {

    private final AppService appService;
    private final AdminGuard adminGuard;

    @GetMapping
    public Result<List<AppEntity>> list(@RequestParam(required = false) String status) {
        return Result.ok(appService.list(status));
    }

    @PutMapping("/{id}")
    public Result<AppEntity> update(@PathVariable Long id,
                                    @RequestHeader(value = "Authorization", required = false) String authorization,
                                    @Valid @RequestBody CfgRequests.AppUpdateRequest request) {
        adminGuard.requireAdmin(authorization);
        return Result.ok(appService.update(id, request));
    }
}
