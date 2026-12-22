package com.target.ufs.product.service.approval;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.approval.ApprovalFlowSaveRequest;
import com.target.ufs.product.entity.approval.AurumApprovalFlow;
import com.target.ufs.product.entity.approval.AurumApprovalNode;

import java.util.List;

public interface ApprovalFlowService {

    Page<AurumApprovalFlow> page(Integer pageNum, Integer pageSize,
                                 String keyword, String bizType, String status);

    AurumApprovalFlow detail(Long id);

    Long create(ApprovalFlowSaveRequest request, Long operatorId);

    void update(Long id, ApprovalFlowSaveRequest request, Long operatorId);

    void delete(Long id);

    void toggleEnabled(Long id, String status, Long operatorId);

    AurumApprovalFlow findEnabledByBizType(String bizType);

    List<AurumApprovalNode> nodes(Long flowId);

    long countNodeRefs(String targetType, Long targetId);
}
