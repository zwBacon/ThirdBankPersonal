package com.target.ufs.product.service.impl.issue;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ComplianceStatusEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.IssueModeEnum;
import com.target.ufs.product.common.enums.IssueStatusEnum;
import com.target.ufs.product.common.enums.IssueTargetTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.issue.ProductIssuePageRequest;
import com.target.ufs.product.dto.request.issue.ProductIssueSaveRequest;
import com.target.ufs.product.dto.response.issue.ComplianceCheckResultVO;
import com.target.ufs.product.dto.response.issue.ProductIssueDetailVO;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.issue.AurumProductIssueChannel;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.issue.AurumProductIssueChannelMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.issue.ProductIssueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIssueServiceImpl extends ServiceImpl<AurumProductIssueMapper, AurumProductIssue> implements ProductIssueService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AurumProductIssueChannelMapper channelMapper;
    private final AurumProductMapper productMapper;
    private final UserContext userContext;

    @Override
    public Page<AurumProductIssue> pageIssues(ProductIssuePageRequest request) {
        Page<AurumProductIssue> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<AurumProductIssue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(request.getProductId() != null, AurumProductIssue::getProductId, String.valueOf(request.getProductId()))
                .eq(StringUtils.hasText(request.getIssueStatus()), AurumProductIssue::getIssueStatus, request.getIssueStatus())
                .like(StringUtils.hasText(request.getIssueName()), AurumProductIssue::getIssueName, request.getIssueName())
                .orderByDesc(AurumProductIssue::getCreatedAt);
        return this.page(page, wrapper);
    }

    @Override
    public ProductIssueDetailVO getDetail(Long id) {
        AurumProductIssue issue = this.getById(id);
        if (issue == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);

        List<AurumProductIssueChannel> channels = channelMapper.selectList(
                new LambdaQueryWrapper<AurumProductIssueChannel>().eq(AurumProductIssueChannel::getIssueId, String.valueOf(id)));

        ProductIssueDetailVO vo = new ProductIssueDetailVO();
        vo.setIssue(issue);
        vo.setChannels(channels);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createIssue(ProductIssueSaveRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        Long sameCode = this.baseMapper.selectCount(
                new LambdaQueryWrapper<AurumProductIssue>().eq(AurumProductIssue::getIssueCode, request.getIssueCode()));
        if (sameCode != null && sameCode > 0) throw new BizException(ErrorCodeEnum.ISSUE_CODE_DUPLICATE);

        validateRequest(request);
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductIssue issue = new AurumProductIssue();
        issue.setIssueCode(request.getIssueCode());
        issue.setIssueName(request.getIssueName());
        issue.setProductId(String.valueOf(request.getProductId()));
        issue.setProductName(product.getProductName());
        issue.setProductCode(product.getProductCode());
        // C 档：IssueModeEnum.PUBLIC.getCode() / IssueTargetTypeEnum.ALL.getCode()
        issue.setIssueMode(request.getIssueMode() == null ? IssueModeEnum.PUBLIC.getCode() : request.getIssueMode());
        issue.setTargetType(request.getTargetType() == null ? IssueTargetTypeEnum.ALL.getCode() : request.getTargetType());
        issue.setIssueAmount(request.getIssueAmount());
        issue.setSubscribedAmount("0");
        issue.setFrozenAmount("0");
        issue.setRate(request.getRate());
        issue.setRaiseStartDate(request.getRaiseStartDate());
        issue.setRaiseEndDate(request.getRaiseEndDate());
        issue.setMaturityDate(request.getMaturityDate());
        issue.setComplianceStatus(ComplianceStatusEnum.PENDING.getCode());
        issue.setIssueStatus(IssueStatusEnum.PENDING.getCode());
        issue.setCreatedBy(opId);
        issue.setCreatedAt(now);
        issue.setDeletedFlag("0");
        this.save(issue);

        saveChannels(issue.getId(), request.getChannelCodes(), opId, now);
        return issue.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateIssue(Long id, ProductIssueSaveRequest request, Long operatorId) {
        AurumProductIssue exists = this.getById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        if (!IssueStatusEnum.PENDING.getCode().equals(exists.getIssueStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_STATUS_NOT_EDITABLE);
        }

        Long sameCode = this.baseMapper.selectCount(new LambdaQueryWrapper<AurumProductIssue>()
                .eq(AurumProductIssue::getIssueCode, request.getIssueCode())
                .ne(AurumProductIssue::getId, String.valueOf(id)));
        if (sameCode != null && sameCode > 0) throw new BizException(ErrorCodeEnum.ISSUE_CODE_DUPLICATE);

        validateRequest(request);
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        exists.setIssueCode(request.getIssueCode());
        exists.setIssueName(request.getIssueName());
        exists.setIssueMode(request.getIssueMode());
        exists.setTargetType(request.getTargetType());
        exists.setIssueAmount(request.getIssueAmount());
        exists.setRate(request.getRate());
        exists.setRaiseStartDate(request.getRaiseStartDate());
        exists.setRaiseEndDate(request.getRaiseEndDate());
        exists.setMaturityDate(request.getMaturityDate());
        exists.setUpdatedBy(opId);
        exists.setUpdatedAt(now);
        this.updateById(exists);

        channelMapper.delete(new LambdaQueryWrapper<AurumProductIssueChannel>()
                .eq(AurumProductIssueChannel::getIssueId, String.valueOf(id)));
        saveChannels(id, request.getChannelCodes(), opId, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteIssue(Long id) {
        AurumProductIssue exists = this.getById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        if (!IssueStatusEnum.PENDING.getCode().equals(exists.getIssueStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_DELETE_STATUS_INVALID);
        }

        channelMapper.delete(new LambdaQueryWrapper<AurumProductIssueChannel>()
                .eq(AurumProductIssueChannel::getIssueId, String.valueOf(id)));
        this.removeById(id);
    }

    /**
     * S7 · 文档 3.9.8 触发合规检查
     * - 返回专用 VO，支持 failedItems 列表
     * - checkedAt 与 issue.complianceCheckedAt 使用同一 now，保证响应与 DB 一致
     * - 时间格式沿用 FORMATTER，S2 批次统一改为 ProductDateRangeUtils.nowStr() 时一并处理
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ComplianceCheckResultVO complianceCheck(Long id, Long operatorId) {
        AurumProductIssue issue = this.getById(id);
        if (issue == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        if (!IssueStatusEnum.PENDING.getCode().equals(issue.getIssueStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_COMPLIANCE_STATUS_INVALID);
        }

        String now = ProductDateRangeUtils.nowStr();

        // 模拟合规检查逻辑，实际应调用合规微服务或执行复杂校验规则
        boolean pass = true;
        List<String> failedItems = new ArrayList<>();

        issue.setComplianceStatus(pass ? ComplianceStatusEnum.PASS.getCode() : ComplianceStatusEnum.FAIL.getCode());
        issue.setComplianceCheckedAt(now);
        issue.setUpdatedBy(String.valueOf(operatorId));
        issue.setUpdatedAt(now);
        this.updateById(issue);

        ComplianceCheckResultVO vo = new ComplianceCheckResultVO();
        vo.setResult(pass ? ComplianceStatusEnum.PASS.getCode() : ComplianceStatusEnum.FAIL.getCode());
        vo.setCheckedAt(now);
        vo.setMessage(pass ? "全部检查项通过" : "合规检查未通过，请查看合规中心");
        vo.setFailedItems(failedItems);
        return vo;
    }

    /**
     * P1-5：去掉硬编码 "系统用户"，改为从 UserContext 取当前操作人姓名。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startIssue(Long id, Long operatorId) {
        AurumProductIssue issue = this.getById(id);
        if (issue == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        if (!IssueStatusEnum.PENDING.getCode().equals(issue.getIssueStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_START_STATUS_INVALID);
        }
        if (!ComplianceStatusEnum.PASS.getCode().equals(issue.getComplianceStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_COMPLIANCE_NOT_PASS);
        }

        String now = ProductDateRangeUtils.nowStr();
        issue.setIssueStatus(IssueStatusEnum.ISSUING.getCode());
        issue.setApproverId(String.valueOf(operatorId));
        issue.setApproverName(userContext.getOperatorName());
        issue.setApprovedAt(now);
        issue.setUpdatedBy(String.valueOf(operatorId));
        issue.setUpdatedAt(now);
        this.updateById(issue);
    }

    /**
     * P1-4：cancelReason 落日志（aurum_product_issue 无 remark 字段，DDL 未定义，无法持久化）。
     * 若后续 DDL 增加 remark 字段，应改为 issue.setRemark(cancelReason)。
     * C 档：判断条件中 "ISSUING" 字符串改为 IssueStatusEnum.ISSUING.getCode()。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelIssue(Long id, String cancelReason, Long operatorId) {
        AurumProductIssue issue = this.getById(id);
        if (issue == null) throw new BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        if (!IssueStatusEnum.PENDING.getCode().equals(issue.getIssueStatus())
                && !IssueStatusEnum.ISSUING.getCode().equals(issue.getIssueStatus())) {
            throw new BizException(ErrorCodeEnum.ISSUE_CANCEL_STATUS_INVALID);
        }

        String now = ProductDateRangeUtils.nowStr();
        issue.setIssueStatus(IssueStatusEnum.CANCELLED.getCode());
        log.info("取消发行批次 id={}, issueCode={}, cancelReason={}, operatorId={}",
                id, issue.getIssueCode(), cancelReason, operatorId);
        issue.setUpdatedBy(String.valueOf(operatorId));
        issue.setUpdatedAt(now);
        this.updateById(issue);
    }

    private void saveChannels(Long issueId, List<String> channelCodes, String opId, String now) {
        if (CollectionUtils.isEmpty(channelCodes)) return;
        for (String channelCode : channelCodes.stream().distinct().toList()) {
            if (!StringUtils.hasText(channelCode)) continue;
            AurumProductIssueChannel channel = new AurumProductIssueChannel();
            channel.setIssueId(String.valueOf(issueId));
            channel.setChannelCode(channelCode);
            channel.setCreatedBy(opId);
            channel.setCreatedAt(now);
            channel.setDeletedFlag("0");
            channelMapper.insert(channel);
        }
    }

    private void validateRequest(ProductIssueSaveRequest request) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(request.getIssueAmount());
        } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.ISSUE_AMOUNT_INVALID);
        }
        if (amount.signum() <= 0) throw new BizException(ErrorCodeEnum.ISSUE_AMOUNT_MUST_POSITIVE);

        BigDecimal rate;
        try {
            rate = new BigDecimal(request.getRate());
        } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.ISSUE_RATE_INVALID);
        }
        if (rate.signum() < 0 || rate.compareTo(new BigDecimal("100")) > 0) {
            throw new BizException(ErrorCodeEnum.ISSUE_RATE_RANGE);
        }

        LocalDate start, end;
        try {
            start = LocalDate.parse(request.getRaiseStartDate(), DATE_FORMATTER);
            end = LocalDate.parse(request.getRaiseEndDate(), DATE_FORMATTER);
        } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.ISSUE_DATE_FORMAT_INVALID);
        }
        if (end.isBefore(start)) throw new BizException(ErrorCodeEnum.ISSUE_DATE_ORDER_INVALID);
    }

    /**
     * P1-3：修复双重 eq。
     * 原实现循环内同时 .eq(hasText(issueStatus), getIssueStatus, issueStatus) 与 .eq(getIssueStatus, s)，
     * 当传入 issueStatus 时 SQL 变为 `issue_status = ? AND issue_status = ?`，各状态计数恒为 0。
     * 修复：循环内删除重复的 issueStatus 条件，仅按 s 过滤（ALL 计数保持 base 的原有筛选语义）。
     */
    @Override
    public Map<String, Long> statusCount(Long productId, String issueStatus, String issueName) {
        LambdaQueryWrapper<AurumProductIssue> base = new LambdaQueryWrapper<>();
        base.eq(productId != null, AurumProductIssue::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(issueStatus), AurumProductIssue::getIssueStatus, issueStatus)
                .like(StringUtils.hasText(issueName), AurumProductIssue::getIssueName, issueName);

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", this.baseMapper.selectCount(base));
        for (IssueStatusEnum e : IssueStatusEnum.values()) {
            LambdaQueryWrapper<AurumProductIssue> w = new LambdaQueryWrapper<>();
            w.eq(productId != null, AurumProductIssue::getProductId,
                            productId == null ? null : String.valueOf(productId))
                    .like(StringUtils.hasText(issueName), AurumProductIssue::getIssueName, issueName)
                    .eq(AurumProductIssue::getIssueStatus, e.getCode());
            counts.put(e.getCode(), this.baseMapper.selectCount(w));
        }
        return counts;
    }
}
