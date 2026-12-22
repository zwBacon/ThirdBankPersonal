package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.dto.v2.response.IssueListResp;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.issue.AurumProductIssueChannel;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueChannelMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.support.DictLabelResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T06：期次列表（契约 §2.6）。
 *
 * <p>{@code saleMode} 由后端按期次状态给出，前端不推导；{@code saleLabel} 取字典 SALE_MODE。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIssueQueryService {

    private static final String RAISING = "RAISING";
    private static final Set<String> HISTORY_STATUS = Set.of("FAILED", "TERMINATED");

    private final ProductStateQueryService stateQueryService;
    private final AurumProductIssueMapper issueMapper;
    private final AurumProductIssueChannelMapper issueChannelMapper;
    private final AurumProductQuotaMapper quotaMapper;
    private final AurumProductChannelPublishMapper channelPublishMapper;
    private final DictLabelResolver dictLabelResolver;

    @Transactional(readOnly = true)
    public IssueListResp get(String productId, String issueLifecycleStatus, boolean includeHistory) {
        AurumProduct p = stateQueryService.load(productId);
        String productCode = p.getProductCode();

        List<AurumProductIssue> issues = issueMapper.selectList(Wrappers.<AurumProductIssue>lambdaQuery()
                .eq(AurumProductIssue::getProductId, productCode)
                .orderByDesc(AurumProductIssue::getIssueSeq)
                .orderByDesc(AurumProductIssue::getId));

        List<AurumProductIssue> filtered = new ArrayList<>();
        for (AurumProductIssue issue : issues) {
            String status = normalizeStatus(issue);
            if (issueLifecycleStatus != null && !issueLifecycleStatus.isBlank()
                    && !issueLifecycleStatus.equalsIgnoreCase(status)) {
                continue;
            }
            if (!includeHistory && HISTORY_STATUS.contains(status)) {
                continue;
            }
            issue.setIssueLifecycleStatus(status);
            filtered.add(issue);
        }
        if (filtered.isEmpty()) {
            IssueListResp empty = new IssueListResp();
            empty.setList(List.of());
            empty.setTotal(0);
            return empty;
        }

        List<String> issueIds = filtered.stream()
                .map(AurumProductIssue::getIssueCode)
                .filter(c -> c != null && !c.isBlank())
                .toList();
        Map<String, AurumProductQuota> quotaByIssue = quotaByIssue(productCode);
        Map<String, List<AurumProductIssueChannel>> channelsByIssue = channels(issueIds);
        Map<String, String> publishByChannel = publishStatus(productCode);
        Map<String, String> saleLabels = dictLabelResolver.labels("SALE_MODE");

        List<IssueListResp.Issue> out = new ArrayList<>();
        for (AurumProductIssue issue : filtered) {
            out.add(toIssue(issue, quotaByIssue.get(issue.getIssueCode()),
                    channelsByIssue.getOrDefault(issue.getIssueCode(), List.of()),
                    publishByChannel, saleLabels));
        }

        IssueListResp resp = new IssueListResp();
        resp.setList(out);
        resp.setTotal(out.size());
        return resp;
    }

    // ==================== 组装 ====================

    private IssueListResp.Issue toIssue(AurumProductIssue issue,
                                        AurumProductQuota quota,
                                        List<AurumProductIssueChannel> channels,
                                        Map<String, String> publishByChannel,
                                        Map<String, String> saleLabels) {
        String status = issue.getIssueLifecycleStatus();
        IssueListResp.Issue out = new IssueListResp.Issue();
        out.setIssueId(issue.getIssueCode());
        out.setIssueCode(issue.getIssueCode());
        out.setIssueName(issue.getIssueName());
        out.setStatus(status);
        out.setRaiseStartDate(issue.getRaiseStartDate());
        out.setRaiseEndDate(issue.getRaiseEndDate());
        out.setEstablishCondition(issue.getEstablishCondition());
        out.setPlannedAmount(money(issue.getIssueAmount()));
        out.setSubscribedAmount(money(issue.getSubscribedAmount()));
        out.setQuotaTotal(money(quotaTotal(issue, quota)));
        out.setQuotaAvailable(money(quotaAvailable(issue, quota)));
        out.setRateSummary(issue.getRate());
        out.setParamVersionId(issue.getParamVersionId());
        out.setAttachmentVersionId(issue.getFileVersionId());

        List<IssueListResp.Channel> channelList = new ArrayList<>();
        for (AurumProductIssueChannel c : channels) {
            IssueListResp.Channel ch = new IssueListResp.Channel();
            ch.setChannelCode(c.getChannelCode());
            ch.setPublishStatus(publishByChannel.getOrDefault(c.getChannelCode(), "NOT_PUBLISHED"));
            channelList.add(ch);
        }
        out.setChannels(channelList);

        String saleMode = saleModeOf(status);
        out.setSaleMode(saleMode);
        out.setSaleLabel(saleMode == null ? null : saleLabels.get(saleMode));

        boolean raising = RAISING.equals(status);
        List<IssueListResp.Action> actions = new ArrayList<>();
        actions.add(action("issue-establish", "成立", raising));
        actions.add(action("issue-fail", "未成立", raising));
        out.setAllowedActions(actions);
        out.setBlockingReasons(new ArrayList<>());
        return out;
    }

    private IssueListResp.Action action(String code, String label, boolean enabled) {
        IssueListResp.Action a = new IssueListResp.Action();
        a.setCode(code);
        a.setLabel(label);
        a.setEnabled(enabled);
        a.setReasonCode(enabled ? null : "GUARD_STATE");
        return a;
    }

    // ==================== 纯函数 ====================

    /** 期次状态 → 销售模式（契约 §2.6）。 */
    public static String saleModeOf(String status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case "RAISING", "SUBSCRIPTION" -> "RESERVATION";
            case "ESTABLISHED", "IN_FORCE" -> "PURCHASABLE";
            default -> null;
        };
    }

    /** 新列优先；旧列做最小兼容。 */
    public static String normalizeStatus(AurumProductIssue issue) {
        if (issue.getIssueLifecycleStatus() != null && !issue.getIssueLifecycleStatus().isBlank()) {
            return issue.getIssueLifecycleStatus();
        }
        String legacy = issue.getIssueStatus();
        if (legacy == null) {
            return RAISING;
        }
        return switch (legacy.toUpperCase()) {
            case "SUBSCRIPTION", "ISSUING", "PENDING_ISSUE" -> RAISING;
            case "ESTABLISHED" -> "ESTABLISHED";
            case "IN_FORCE", "ON_SALE" -> "IN_FORCE";
            case "FAILED" -> "FAILED";
            case "TERMINATED" -> "TERMINATED";
            default -> legacy;
        };
    }

    private BigDecimal quotaTotal(AurumProductIssue issue, AurumProductQuota quota) {
        if (quota != null && quota.getTotalAmount() != null) {
            return new BigDecimal(quota.getTotalAmount());
        }
        if (issue.getIssueQuota() != null) {
            return new BigDecimal(issue.getIssueQuota());
        }
        return issue.getIssueAmount() == null ? BigDecimal.ZERO : new BigDecimal(issue.getIssueAmount());
    }

    private BigDecimal quotaAvailable(AurumProductIssue issue, AurumProductQuota quota) {
        if (quota != null && quota.getAvailableAmount() != null) {
            return new BigDecimal(quota.getAvailableAmount());
        }
        BigDecimal total = quotaTotal(issue, quota);
        BigDecimal used = num(issue.getSubscribedAmount()).add(num(issue.getFrozenAmount()));
        return total.subtract(used);
    }

    private BigDecimal num(String v) {
        return v == null || v.isBlank() ? BigDecimal.ZERO : new BigDecimal(v);
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String money(String v) {
        return money(v == null || v.isBlank() ? null : new BigDecimal(v));
    }

    // ==================== 数据加载 ====================

    private Map<String, AurumProductQuota> quotaByIssue(String productCode) {
        List<AurumProductQuota> quotas = quotaMapper.selectList(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, productCode)
                .isNotNull(AurumProductQuota::getIssueId));
        Map<String, AurumProductQuota> map = new HashMap<>();
        for (AurumProductQuota q : quotas) {
            map.put(q.getIssueId(), q);
        }
        return map;
    }

    private Map<String, List<AurumProductIssueChannel>> channels(List<String> issueIds) {
        if (issueIds.isEmpty()) {
            return Map.of();
        }
        List<AurumProductIssueChannel> rows = issueChannelMapper.selectList(
                Wrappers.<AurumProductIssueChannel>lambdaQuery()
                        .in(AurumProductIssueChannel::getIssueId, issueIds));
        Map<String, List<AurumProductIssueChannel>> map = new LinkedHashMap<>();
        for (AurumProductIssueChannel row : rows) {
            map.computeIfAbsent(row.getIssueId(), k -> new ArrayList<>()).add(row);
        }
        return map;
    }

    private Map<String, String> publishStatus(String productCode) {
        List<AurumProductChannelPublish> rows = channelPublishMapper.selectList(
                Wrappers.<AurumProductChannelPublish>lambdaQuery()
                        .eq(AurumProductChannelPublish::getProductId, productCode));
        Map<String, String> map = new HashMap<>();
        for (AurumProductChannelPublish row : rows) {
            map.put(row.getChannelCode(), row.getPublishStatus());
        }
        return map;
    }
}
