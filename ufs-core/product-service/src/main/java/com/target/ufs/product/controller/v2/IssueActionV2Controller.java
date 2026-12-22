package com.target.ufs.product.controller.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.IssueActionRequest;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.service.v2.ProductStateQueryService;
import com.target.ufs.product.service.v2.action.ActionExecutor;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * T15：期次动作专用路径（契约 §2.6），底层复用 {@code issue-establish / issue-fail}。
 */
@RestController
@RequestMapping("/v2/issues")
@RequiredArgsConstructor
public class IssueActionV2Controller {

    private final AurumProductIssueMapper issueMapper;
    private final ProductStateQueryService stateQueryService;
    private final ActionExecutor actionExecutor;

    @PostMapping("/{issueId}/establish")
    public Result<ActionResponse> establish(@PathVariable String issueId,
                                            @RequestBody(required = false) IssueActionRequest body) {
        IssueActionRequest req = body == null ? new IssueActionRequest() : body;
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("issueId", issueId);
        if (req.getEstablishedAt() != null) {
            params.put("establishedAt", req.getEstablishedAt());
        }
        if (req.getAmount() != null) {
            params.put("amount", req.getAmount());
        }
        return Result.ok(execute(issueId, ProductActionCodeEnum.ISSUE_ESTABLISH, req, params));
    }

    @PostMapping("/{issueId}/fail")
    public Result<ActionResponse> fail(@PathVariable String issueId,
                                       @RequestBody(required = false) IssueActionRequest body) {
        IssueActionRequest req = body == null ? new IssueActionRequest() : body;
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("issueId", issueId);
        params.put("failReason", req.getFailReason() != null ? req.getFailReason() : req.getReason());
        return Result.ok(execute(issueId, ProductActionCodeEnum.ISSUE_FAIL, req, params));
    }

    private ActionResponse execute(String issueId, ProductActionCodeEnum action,
                                   IssueActionRequest req, Map<String, Object> params) {
        AurumProductIssue issue = loadIssue(issueId);
        AurumProduct product = stateQueryService.load(issue.getProductId());
        ActionRequest request = ActionRequest.builder()
                .productId(product.getProductCode())
                .expectedVersion(req.getExpectedVersion() != null ? req.getExpectedVersion() : product.getVersion())
                .idempotencyKey(req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()
                        ? req.getIdempotencyKey()
                        : "issue-" + issue.getIssueCode() + "-" + action.getCode() + "-" + UUID.randomUUID())
                .params(params)
                .reason(req.getReason())
                .build();
        return actionExecutor.execute(action, request);
    }

    private AurumProductIssue loadIssue(String issueId) {
        AurumProductIssue issue = issueMapper.selectOne(Wrappers.<AurumProductIssue>lambdaQuery()
                .eq(AurumProductIssue::getIssueCode, issueId)
                .last("limit 1"));
        if (issue == null && issueId != null && issueId.matches("\\d+")) {
            issue = issueMapper.selectById(Long.valueOf(issueId));
        }
        if (issue == null) {
            throw new V2BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        }
        return issue;
    }
}
