package com.target.ydbank.config.approval.controller;

import com.target.ydbank.config.approval.dto.DelegateAddDTO;
import com.target.ydbank.config.approval.dto.DelegateUpdateDTO;
import com.target.ydbank.config.approval.dto.DelegateVO;
import com.target.ydbank.config.approval.service.ApprovalDelegateService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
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
 * 审批委托接口。
 * <p>
 * 依据《平台能力》10.4：委托期内任务同时可由被委托人处理，委托不得形成环。
 */
@RestController
@RequestMapping("/config/platform/approval/delegate")
@Validated
public class ApprovalDelegateController {

    /** 所属页面菜单编码：审批流配置 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_APPROVAL";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ApprovalDelegateService approvalDelegateService;

    public ApprovalDelegateController(ApprovalDelegateService approvalDelegateService) {
        this.approvalDelegateService = approvalDelegateService;
    }

    /**
     * 查询委托清单。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_DELEGATE_QUERY", name = "审批委托查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<List<DelegateVO>> list(@RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(approvalDelegateService.list(moduleCode));
    }

    /**
     * 新增委托。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_DELEGATE_ADD", name = "审批委托新增",
            type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody DelegateAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                            String idempotentKey) {
        return Result.ok(approvalDelegateService.add(dto, idempotentKey));
    }

    /**
     * 修改委托期限与业务类型。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_DELEGATE_UPDATE", name = "审批委托修改",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{delegateId}")
    public Result<Void> update(@PathVariable("delegateId") Long delegateId,
                               @Valid @RequestBody DelegateUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalDelegateService.update(delegateId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 撤销委托。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_DELEGATE_REVOKE", name = "审批委托撤销",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{delegateId}/revoke")
    public Result<Void> revoke(@PathVariable("delegateId") Long delegateId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalDelegateService.revoke(delegateId, idempotentKey);
        return Result.ok();
    }
}
