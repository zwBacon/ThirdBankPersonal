package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.entity.config.AttachmentRuleConfig;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.mapper.config.AttachmentRuleConfigMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.v2.support.DictLabelResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T07：1+9 逐项读取（契约 §2.7）。
 *
 * <p>清单由 {@code aurum_attachment_rule_config} 决定，文件来自 {@code aurum_sale_file}；
 * {@code genStatus} 出口统一走 ATTACHMENT_GEN_STATUS 码，不回显 source 原值。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SaleFileQueryService {

    private static final String NOT_STARTED = "NOT_STARTED";
    private static final String GENERATED = "GENERATED";
    private static final String UPLOADED = "UPLOADED";

    private final ProductStateQueryService stateQueryService;
    private final AttachmentRuleConfigMapper attachmentRuleConfigMapper;
    private final AurumSaleFileMapper saleFileMapper;
    private final DictLabelResolver dictLabelResolver;

    @Transactional(readOnly = true)
    public SaleFileListResp get(String productId, String paramVersionId) {
        AurumProduct p = stateQueryService.load(productId);
        String versionId = paramVersionId != null && !paramVersionId.isBlank()
                ? paramVersionId
                : p.getCurrentParamVersionId();

        List<AttachmentRuleConfig> rules = attachmentRuleConfigMapper.selectList(
                Wrappers.<AttachmentRuleConfig>lambdaQuery()
                        .eq(AttachmentRuleConfig::getProductType, stateQueryService.snapshotType(p))
                        .eq(AttachmentRuleConfig::getStatus, "ENABLED"));
        rules = new ArrayList<>(rules);
        rules.sort(Comparator.comparingInt(r -> seqOf(r.getDocType())));

        Map<String, AurumSaleFile> files = files(p.getProductCode(), versionId);
        Map<String, String> docLabels = dictLabelResolver.labels("DOC_TYPE");

        List<SaleFileListResp.Item> items = new ArrayList<>();
        for (AttachmentRuleConfig rule : rules) {
            items.add(toItem(rule, files.get(rule.getDocType()), docLabels));
        }

        SaleFileListResp resp = new SaleFileListResp();
        resp.setSummary(summarize(items));
        resp.setItems(items);
        return resp;
    }

    // ==================== 纯函数 ====================

    /** 1 份说明书 + 9 附件的固定顺序。 */
    public static int seqOf(String docType) {
        if (docType == null) {
            return Integer.MAX_VALUE;
        }
        if ("DOC_SPEC".equals(docType)) {
            return 1;
        }
        if (docType.startsWith("ATTACH_")) {
            try {
                return Integer.parseInt(docType.substring("ATTACH_".length())) + 1;
            } catch (NumberFormatException e) {
                return Integer.MAX_VALUE;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** source → ATTACHMENT_GEN_STATUS（NOT_STARTED / GENERATED / UPLOADED）。 */
    public static String genStatusOf(String source) {
        if (source == null || source.isBlank()) {
            return NOT_STARTED;
        }
        String s = source.trim().toUpperCase();
        if (s.startsWith(GENERATED)) {
            return GENERATED;
        }
        if (s.startsWith(UPLOADED)) {
            return UPLOADED;
        }
        return NOT_STARTED;
    }

    /** summary 汇总：任一 FAILED → FAILED；全部 PASSED/WAIVED → PASSED/WAIVED；否则 PARTIAL/NOT_STARTED。 */
    public static SaleFileListResp.Summary summarize(List<SaleFileListResp.Item> items) {
        SaleFileListResp.Summary s = new SaleFileListResp.Summary();
        s.setTotal(items.size());
        for (SaleFileListResp.Item item : items) {
            switch (item.getVerifyStatus() == null ? "PENDING" : item.getVerifyStatus()) {
                case "PASSED" -> s.setPassed(s.getPassed() + 1);
                case "FAILED" -> s.setFailed(s.getFailed() + 1);
                case "WAIVED" -> s.setWaived(s.getWaived() + 1);
                default -> s.setPending(s.getPending() + 1);
            }
        }
        if (s.getTotal() == 0) {
            s.setStatus("NOT_STARTED");
        } else if (s.getFailed() > 0) {
            s.setStatus("FAILED");
        } else if (s.getPassed() + s.getWaived() == s.getTotal()) {
            s.setStatus(s.getPassed() > 0 ? "PASSED" : "WAIVED");
        } else if (s.getPending() == s.getTotal()) {
            s.setStatus("NOT_STARTED");
        } else {
            s.setStatus("PARTIAL");
        }
        return s;
    }

    // ==================== 组装 ====================

    private SaleFileListResp.Item toItem(AttachmentRuleConfig rule, AurumSaleFile file,
                                         Map<String, String> docLabels) {
        SaleFileListResp.Item item = new SaleFileListResp.Item();
        item.setItemCode(rule.getDocType());
        item.setItemName(docLabels.getOrDefault(rule.getDocType(), rule.getDocType()));
        item.setSeqNo(seqOf(rule.getDocType()));
        item.setRequired(isTrue(rule.getRequiredFlag()));
        item.setSourceMode(rule.getSourceMode());
        item.setRuleSource("PRODUCT_TYPE");
        item.setRuleVersion(rule.getVersion() == null ? null : String.valueOf(rule.getVersion()));
        if (file != null) {
            item.setTemplateId(file.getTemplateId());
            item.setTemplateVersion(file.getTemplateVersion());
            item.setFileId(file.getId() == null ? null : String.valueOf(file.getId()));
            item.setFileVersion(file.getFileVersion());
            item.setGenStatus(genStatusOf(file.getSource()));
            item.setVerifyStatus(file.getVerifyStatus() == null ? "PENDING" : file.getVerifyStatus());
            item.setWaiverReason(file.getWaiveReason());
            item.setApprovalRef(file.getApprovalInstanceId());
            item.setReviewer(file.getReviewer());
            item.setReviewTime(file.getReviewTime());
        } else {
            item.setGenStatus(NOT_STARTED);
            item.setVerifyStatus("PENDING");
        }
        item.setAllowedActions(actions(rule, file));
        return item;
    }

    private List<SaleFileListResp.Action> actions(AttachmentRuleConfig rule, AurumSaleFile file) {
        String verifyStatus = file == null ? null : file.getVerifyStatus();
        boolean verifyEnabled = file != null
                && !NOT_STARTED.equals(genStatusOf(file.getSource()))
                && !"PASSED".equals(verifyStatus)
                && !"WAIVED".equals(verifyStatus);
        boolean waiveEnabled = file != null
                && isTrue(rule.getWaiveAllowed())
                && !"WAIVED".equals(verifyStatus);

        List<SaleFileListResp.Action> list = new ArrayList<>();
        list.add(action("verify-attachment", "复核", verifyEnabled));
        list.add(action("waive-attachment", "豁免", waiveEnabled));
        return list;
    }

    private SaleFileListResp.Action action(String code, String label, boolean enabled) {
        SaleFileListResp.Action a = new SaleFileListResp.Action();
        a.setCode(code);
        a.setLabel(label);
        a.setEnabled(enabled);
        a.setReasonCode(enabled ? null : "GUARD_FILE_INCOMPLETE");
        return a;
    }

    private boolean isTrue(String v) {
        return ProductStateQueryService.isTrue(v);
    }

    // ==================== 数据加载 ====================

    private Map<String, AurumSaleFile> files(String productCode, String versionId) {
        if (versionId == null || versionId.isBlank()) {
            return Map.of();
        }
        List<AurumSaleFile> rows = saleFileMapper.selectList(Wrappers.<AurumSaleFile>lambdaQuery()
                .eq(AurumSaleFile::getProductId, productCode)
                .eq(AurumSaleFile::getParamVersionId, versionId));
        Map<String, AurumSaleFile> map = new LinkedHashMap<>();
        for (AurumSaleFile f : rows) {
            map.put(f.getFileType(), f);
        }
        return map;
    }
}
