package com.target.ydbank.config.approval.controller;

import com.target.ydbank.config.approval.dto.FlowAddDTO;
import com.target.ydbank.config.approval.dto.FlowDetailVO;
import com.target.ydbank.config.approval.dto.FlowNodeSaveDTO;
import com.target.ydbank.config.approval.dto.FlowQueryDTO;
import com.target.ydbank.config.approval.dto.FlowUpdateDTO;
import com.target.ydbank.config.approval.dto.FlowVO;
import com.target.ydbank.config.approval.service.ApprovalFlowService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 审批流模板接口。
 * <p>
 * 依据《平台能力》10.1、R-014、R-015：固定三节点名称与顺序不可改，同模块同业务类型仅允许一条启用中的模板。
 */
@RestController
@RequestMapping("/config/platform/approval/flow")
@Validated
public class ApprovalFlowController {

    /** 所属页面菜单编码：审批流配置 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_APPROVAL";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ApprovalFlowService approvalFlowService;

    public ApprovalFlowController(ApprovalFlowService approvalFlowService) {
        this.approvalFlowService = approvalFlowService;
    }

    /**
     * 查询审批流模板列表。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_QUERY", name = "审批流查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<List<FlowVO>> list(@Valid FlowQueryDTO query) {
        return Result.ok(approvalFlowService.list(query));
    }

    /**
     * 审批流模板详情与流程预览。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_QUERY", name = "审批流查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{flowId}")
    public Result<FlowDetailVO> detail(@PathVariable("flowId") Long flowId,
                                       @RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(approvalFlowService.getDetail(flowId, moduleCode));
    }

    /**
     * 新增审批流模板，自动创建固定三节点。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_ADD", name = "审批流新增",
            type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody FlowAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                            String idempotentKey) {
        return Result.ok(approvalFlowService.add(dto, idempotentKey));
    }

    /**
     * 修改审批流模板基础信息。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_UPDATE", name = "审批流修改",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{flowId}")
    public Result<Void> update(@PathVariable("flowId") Long flowId,
                               @Valid @RequestBody FlowUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalFlowService.update(flowId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 节点编排：整体提交节点列表。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_NODE", name = "审批节点编排",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{flowId}/nodes")
    public Result<Void> saveNodes(@PathVariable("flowId") Long flowId,
                                  @Valid @RequestBody FlowNodeSaveDTO dto,
                                  @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                  String idempotentKey) {
        approvalFlowService.saveNodes(flowId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用模板。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_STATUS", name = "审批流启停",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{flowId}/enable")
    public Result<Void> enable(@PathVariable("flowId") Long flowId,
                               @RequestParam(value = "moduleCode", required = false) String moduleCode,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalFlowService.enable(flowId, moduleCode, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用模板。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_STATUS", name = "审批流启停",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{flowId}/disable")
    public Result<Void> disable(@PathVariable("flowId") Long flowId,
                                @RequestParam(value = "moduleCode", required = false) String moduleCode,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        approvalFlowService.disable(flowId, moduleCode, idempotentKey);
        return Result.ok();
    }

    /**
     * 复制模板。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_COPY", name = "审批流复制",
            type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping("/{flowId}/copy")
    public Result<Long> copy(@PathVariable("flowId") Long flowId,
                             @RequestParam(value = "moduleCode", required = false) String moduleCode,
                             @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                             String idempotentKey) {
        return Result.ok(approvalFlowService.copy(flowId, moduleCode, idempotentKey));
    }

    /**
     * 删除模板：启用中的模板不可删除。
     */
    @Permission(code = "CONFIG_PLATFORM_APPROVAL_FLOW_DELETE", name = "审批流删除",
            type = PermissionType.DELETE, page = PAGE_CODE)
    @DeleteMapping("/{flowId}")
    public Result<Void> delete(@PathVariable("flowId") Long flowId,
                               @RequestParam(value = "moduleCode", required = false) String moduleCode,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        approvalFlowService.delete(flowId, moduleCode, idempotentKey);
        return Result.ok();
    }
}
