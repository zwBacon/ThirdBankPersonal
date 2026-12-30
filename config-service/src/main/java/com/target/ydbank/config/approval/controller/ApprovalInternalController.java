package com.target.ydbank.config.approval.controller;

import com.target.ydbank.config.approval.dto.InstanceVO;
import com.target.ydbank.config.approval.dto.SubmitDTO;
import com.target.ydbank.config.approval.service.ApprovalEngineService;
import com.target.ydbank.config.feign.ConfigApprovalFeignApi;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import org.springframework.web.bind.annotation.RestController;

/**
 * 配置中心审批契约实现（服务间内部接口，挂载 /config/internal 前缀，禁止经网关对外开放）。
 * <p>
 * 提交人身份取契约入参并临时写入用户上下文，接口返回后立即还原，避免污染调用线程。
 */
@RestController
public class ApprovalInternalController implements ConfigApprovalFeignApi {

    private final ApprovalEngineService approvalEngineService;

    public ApprovalInternalController(ApprovalEngineService approvalEngineService) {
        this.approvalEngineService = approvalEngineService;
    }

    @Override
    public Result<ApprovalInstanceDTO> submit(ApprovalSubmitCommand command, String idempotentKey) {
        Long previous = UserContextHolder.get();
        try {
            UserContextHolder.set(command.getSubmitUserId());
            SubmitDTO dto = new SubmitDTO();
            dto.setModuleCode(command.getModuleCode());
            dto.setBizType(command.getBizType());
            dto.setBizId(command.getBizId());
            dto.setBizNo(command.getBizNo());
            dto.setBizTitle(command.getBizTitle());
            dto.setUrgency(command.getUrgency());
            dto.setRemark(command.getRemark());
            String instanceNo = approvalEngineService.submit(dto, idempotentKey);
            return Result.ok(toDTO(approvalEngineService.getInstanceByBiz(command.getModuleCode(),
                    command.getBizType(), command.getBizId()), instanceNo));
        } finally {
            UserContextHolder.set(previous);
        }
    }

    @Override
    public Result<Boolean> hasEnabledFlow(String moduleCode, String bizType) {
        return Result.ok(approvalEngineService.hasEnabledFlow(moduleCode, bizType));
    }

    @Override
    public Result<Void> manualSubmit(Long instanceId, String idempotentKey) {
        approvalEngineService.manualSubmit(instanceId, idempotentKey);
        return Result.ok();
    }

    @Override
    public Result<ApprovalInstanceDTO> getInstanceByBiz(String moduleCode, String bizType, String bizId) {
        return Result.ok(toDTO(approvalEngineService.getInstanceByBiz(moduleCode, bizType, bizId), null));
    }

    @Override
    public Result<Long> countPendingTasks(Long userId, String moduleCode) {
        return Result.ok(approvalEngineService.countPendingTasks(userId, moduleCode));
    }

    private ApprovalInstanceDTO toDTO(InstanceVO instance, String instanceNo) {
        if (instance == null) {
            ApprovalInstanceDTO dto = new ApprovalInstanceDTO();
            dto.setInstanceNo(instanceNo);
            return dto;
        }
        ApprovalInstanceDTO dto = new ApprovalInstanceDTO();
        dto.setId(instance.getId());
        dto.setInstanceNo(instance.getInstanceNo());
        dto.setModuleCode(instance.getModuleCode());
        dto.setBizType(instance.getBizType());
        dto.setBizId(instance.getBizId());
        dto.setBizNo(instance.getBizNo());
        dto.setTitle(instance.getTitle());
        dto.setUrgency(instance.getUrgency());
        dto.setStatus(instance.getStatus());
        dto.setCurrentNodeName(instance.getCurrentNodeName());
        dto.setSubmitUserId(instance.getSubmitUserId());
        dto.setSubmitTime(instance.getSubmitTime());
        dto.setDeadline(instance.getDeadline());
        return dto;
    }
}
