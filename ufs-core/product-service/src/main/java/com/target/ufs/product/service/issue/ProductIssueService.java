package com.target.ufs.product.service.issue;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.product.dto.request.issue.ProductIssuePageRequest;
import com.target.ufs.product.dto.request.issue.ProductIssueSaveRequest;
import com.target.ufs.product.dto.response.issue.ComplianceCheckResultVO;
import com.target.ufs.product.dto.response.issue.ProductIssueDetailVO;
import com.target.ufs.product.entity.issue.AurumProductIssue;

import java.util.Map;

public interface ProductIssueService extends IService<AurumProductIssue> {

    Page<AurumProductIssue> pageIssues(ProductIssuePageRequest request);

    ProductIssueDetailVO getDetail(Long id);

    Long createIssue(ProductIssueSaveRequest request, Long operatorId);

    void updateIssue(Long id, ProductIssueSaveRequest request, Long operatorId);

    void deleteIssue(Long id);

    /** 文档 3.9.8 触发合规检查 */
    ComplianceCheckResultVO complianceCheck(Long id, Long operatorId);

    void startIssue(Long id, Long operatorId);

    void cancelIssue(Long id, String cancelReason, Long operatorId);

    /** 文档 3.9.9 状态计数 */
    Map<String, Long> statusCount(Long productId, String issueStatus, String issueName);
}