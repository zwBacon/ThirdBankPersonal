package com.target.ydbank.config.approval.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.approval.dto.ApproveDTO;
import com.target.ydbank.config.approval.dto.HistoryVO;
import com.target.ydbank.config.approval.dto.InstanceDetailVO;
import com.target.ydbank.config.approval.dto.InstanceQueryDTO;
import com.target.ydbank.config.approval.dto.InstanceVO;
import com.target.ydbank.config.approval.dto.RejectDTO;
import com.target.ydbank.config.approval.dto.ReturnDTO;
import com.target.ydbank.config.approval.dto.SubmitDTO;
import com.target.ydbank.config.approval.dto.TaskQueryDTO;
import com.target.ydbank.config.approval.dto.TaskVO;
import com.target.ydbank.config.approval.dto.TimeoutStatVO;
import com.target.ydbank.config.approval.dto.TransferDTO;
import com.target.ydbank.config.approval.service.ApprovalEngineService;
import com.target.ydbank.config.approval.service.ApprovalTimeoutService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 待审批任务接口。
 * <p>
 * 依据《平台能力》10.2、10.3：默认视图为「与我相关」，角标仅在存在轮到当前用户审批的任务时出现；
 * 审批动作一律走状态条件更新（R-034），写操作携带幂等键（R-035）。
 */
@RestController
@RequestMapping("/config/platform/approval/task")
@Validated
public class ApprovalTaskController {

    /** 所属页面菜单编码：待审批任务 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_APPROVAL_TASK";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ApprovalEngineService approvalEngineService;

    private final ApprovalTimeoutService approvalTimeoutService;

    public ApprovalTaskController(ApprovalEngineService approvalEngineService,
                                  ApprovalTimeoutService approvalTimeoutService) {
        this.approvalEngineService = approvalEngineService;
        this.approvalTimeoutService = approvalTimeoutService;
    }

    /**
     * 业务提交审批。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_SUBMIT", name = "提交审批",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/submit")
    public Result<String> submit(@Valid @RequestBody SubmitDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        return Result.ok(approvalEngineService.submit(dto, idempotentKey));
    }

    /**
     * 台账手动提交：无模板落地的待审批实例重新发起。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_SUBMIT", name = "提交审批",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/instances/{instanceId}/manual-submit")
    public Result<Void> manualSubmit(@PathVariable("instanceId") Long instanceId,
                                     @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                     String idempotentKey) {
        approvalEngineService.manualSubmit(instanceId, idempotentKey);
        return Result.ok();
    }

    /**
     * 待我审批任务分页。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<Page<TaskVO>> pageTasks(@Valid TaskQueryDTO query) {
        return Result.ok(approvalEngineService.pageTasks(query));
    }

    /**
     * 我提交的实例分页。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/submitted")
    public Result<Page<InstanceVO>> pageSubmitted(@Valid InstanceQueryDTO query) {
        return Result.ok(approvalEngineService.pageSubmitted(query));
    }

    /**
     * 抄送我的实例清单。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/carbon-copy")
    public Result<List<InstanceVO>> listCarbonCopy(
            @RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(approvalEngineService.listCarbonCopy(moduleCode));
    }

    /**
     * 菜单角标：当前用户待审批任务数。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/pending-count")
    public Result<Long> pendingCount() {
        return Result.ok(approvalEngineService.pendingCount());
    }

    /**
     * 实例详情：含任务清单与审批历史。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/instances/{instanceId}")
    public Result<InstanceDetailVO> instanceDetail(@PathVariable("instanceId") Long instanceId) {
        return Result.ok(approvalEngineService.getInstance(instanceId));
    }

    /**
     * 审批历史（Timeline）。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_QUERY", name = "待审批任务查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/instances/{instanceId}/history")
    public Result<List<HistoryVO>> history(@PathVariable("instanceId") Long instanceId) {
        return Result.ok(approvalEngineService.listHistory(instanceId));
    }

    /**
     * 审批通过。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_APPROVE", name = "审批通过",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/{taskId}/approve")
    public Result<Void> approve(@PathVariable("taskId") Long taskId,
                                @Valid @RequestBody ApproveDTO dto,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        approvalEngineService.approve(taskId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 审批拒绝。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_APPROVE", name = "审批通过",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/{taskId}/reject")
    public Result<Void> reject(@PathVariable("taskId") Long taskId,
                               @Valid @RequestBody RejectDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalEngineService.reject(taskId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 审批退回。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_APPROVE", name = "审批通过",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/{taskId}/return")
    public Result<Void> returnBack(@PathVariable("taskId") Long taskId,
                                   @Valid @RequestBody ReturnDTO dto,
                                   @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                   String idempotentKey) {
        approvalEngineService.returnBack(taskId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 加签转办。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_TRANSFER", name = "审批转办",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/{taskId}/transfer")
    public Result<Void> transfer(@PathVariable("taskId") Long taskId,
                                 @Valid @RequestBody TransferDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        approvalEngineService.transfer(taskId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 任务提醒。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_REMIND", name = "审批提醒",
            type = PermissionType.OTHER, page = PAGE_CODE)
    @PostMapping("/{taskId}/remind")
    public Result<Void> remind(@PathVariable("taskId") Long taskId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalEngineService.remind(taskId, idempotentKey);
        return Result.ok();
    }

    /**
     * 终止审批流程。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_APPROVE", name = "审批通过",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/instances/{instanceId}/terminate")
    public Result<Void> terminate(@PathVariable("instanceId") Long instanceId,
                                  @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                  String idempotentKey) {
        approvalEngineService.terminate(instanceId, idempotentKey);
        return Result.ok();
    }

    /**
     * 超时统计：总量与按审批人明细。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_TASK_TIMEOUT", name = "审批超时统计",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/timeout-statistics")
    public Result<TimeoutStatVO> timeoutStatistics(
            @RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(approvalTimeoutService.statistics(moduleCode));
    }
}
