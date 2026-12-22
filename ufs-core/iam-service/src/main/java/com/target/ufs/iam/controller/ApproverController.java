package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.service.ApproverService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/approvers")
@RequiredArgsConstructor
public class ApproverController {

    private final ApproverService approverService;

    @GetMapping("/tree")
    public Result<List<CfgVO.ApproverOrgVO>> tree() {
        return Result.ok(approverService.tree());
    }

    @GetMapping("/users")
    public Result<List<CfgVO.ApproverUserVO>> users(@RequestParam Long positionId) {
        return Result.ok(approverService.users(positionId));
    }

    @GetMapping("/validate")
    public Result<CfgVO.ApproverValidateVO> validate(@RequestParam(required = false) Long orgId,
                                                     @RequestParam(required = false) Long deptId,
                                                     @RequestParam(required = false) Long positionId,
                                                     @RequestParam(required = false) Long userId) {
        return Result.ok(approverService.validate(orgId, deptId, positionId, userId));
    }
}
