package com.target.ufs.product.service.approval;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.approval.ApprovalHandleRequest;
import com.target.ufs.product.dto.request.approval.ApprovalSubmitRequest;
import com.target.ufs.product.dto.response.approval.ApprovalInstanceDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalTask;

public interface ApprovalService {

    Long startApproval(String bizType, Long bizId, String bizTitle, Long flowId, Long operatorId);

    void handle(ApprovalHandleRequest request, Long operatorId);

    ApprovalInstanceDetailVO getInstanceDetail(Long instanceId);

    Page<AurumApprovalInstance> pageInstances(Integer pageNum, Integer pageSize,
                                              String bizType, Long bizId, String status);

    Page<com.target.ufs.product.dto.response.approval.ApprovalTaskVO> pageTodoTasks(
            Integer pageNum, Integer pageSize, String approverId, String approverRole,
            String status, String bizType, String urgency, String lifecycleStage, String productCatalogId);

    /** 审批中心-历史（非 PENDING），按实例结果与完成时间筛选 */
    Page<com.target.ufs.product.dto.response.approval.ApprovalTaskVO> pageHistory(
            Integer pageNum, Integer pageSize, String bizType, String result,
            String startDate, String endDate);

    /** S14：返回 SubmitResultVO（instanceId + instanceCode） */
    SubmitResultVO submit(ApprovalSubmitRequest request, Long operatorId);

    /** 撤回：仅提交人可撤回进行中的审批实例 */
    void withdraw(Long instanceId, Long operatorId);
}