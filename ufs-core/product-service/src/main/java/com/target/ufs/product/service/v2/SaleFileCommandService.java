package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.SaleFileCommandRequest;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.entity.config.AttachmentRuleConfig;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.mapper.config.AttachmentRuleConfigMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.v2.action.ActionExecutor;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import com.target.ufs.product.service.v2.support.AuditLogWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * T16：1+9 生成 / 上传写入；豁免 / 复核委托 {@link ActionExecutor}（动作码统一）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SaleFileCommandService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ProductStateQueryService stateQueryService;
    private final AttachmentRuleConfigMapper ruleConfigMapper;
    private final AurumSaleFileMapper saleFileMapper;
    private final SaleFileQueryService saleFileQueryService;
    private final ActionExecutor actionExecutor;
    private final AuditLogWriter auditLogWriter;

    @Transactional
    public SaleFileListResp generate(String productId, SaleFileCommandRequest req) {
        AurumProduct p = stateQueryService.load(productId);
        String versionId = versionId(p, req.getParamVersionId());

        List<AttachmentRuleConfig> rules = rules(p);
        List<String> targets = req.getItemCodes() == null || req.getItemCodes().isEmpty()
                ? rules.stream().filter(r -> isGenerated(r.getSourceMode())).map(AttachmentRuleConfig::getDocType).toList()
                : req.getItemCodes();

        for (String docType : targets) {
            AttachmentRuleConfig rule = rules.stream()
                    .filter(r -> docType.equals(r.getDocType()))
                    .findFirst().orElse(null);
            AurumSaleFile file = find(p.getProductCode(), versionId, docType);
            if (file == null) {
                file = new AurumSaleFile();
                file.setProductId(p.getProductCode());
                file.setParamVersionId(versionId);
                file.setFileType(docType);
                file.setSource("GENERATED");
                file.setGeneratedAt(now());
                file.setFileVersion(nextFileVersion(p.getProductCode(), versionId, docType));
                file.setRequiredFlag(rule == null ? "TRUE" : rule.getRequiredFlag());
                file.setRuleSource("PRODUCT_TYPE");
                file.setRuleVersion(rule == null ? null : String.valueOf(rule.getVersion()));
                file.setVerifyStatus("PENDING");
                saleFileMapper.insert(file);
            } else if (isGenerated(file.getSource())) {
                file.setGeneratedAt(now());
                saleFileMapper.updateById(file);
            }
        }

        auditLogWriter.success("sale-files-generate", AuditOperationTypeEnum.FILE_GENERATE.name(), p,
                "1+9 生成", null, String.join(",", targets));
        return saleFileQueryService.get(p.getProductCode(), versionId);
    }

    @Transactional
    public SaleFileListResp upload(String productId, SaleFileCommandRequest req) {
        AurumProduct p = stateQueryService.load(productId);
        String versionId = versionId(p, req.getParamVersionId());
        String docType = requireItemCode(req);
        AttachmentRuleConfig rule = rules(p).stream()
                .filter(r -> docType.equals(r.getDocType()))
                .findFirst().orElse(null);

        AurumSaleFile file = find(p.getProductCode(), versionId, docType);
        if (file == null) {
            file = new AurumSaleFile();
            file.setProductId(p.getProductCode());
            file.setParamVersionId(versionId);
            file.setFileType(docType);
            file.setFileVersion(nextFileVersion(p.getProductCode(), versionId, docType));
            file.setRequiredFlag(rule == null ? "TRUE" : rule.getRequiredFlag());
            file.setRuleSource("PRODUCT_TYPE");
            file.setRuleVersion(rule == null ? null : String.valueOf(rule.getVersion()));
            file.setSource("UPLOADED");
            fillFile(file, req);
            file.setVerifyStatus("PENDING");
            saleFileMapper.insert(file);
        } else {
            file.setSource("UPLOADED");
            fillFile(file, req);
            file.setVerifyStatus("PENDING");
            saleFileMapper.updateById(file);
        }

        auditLogWriter.success("sale-files-upload", AuditOperationTypeEnum.FILE_UPLOAD.name(), p,
                "1+9 上传", null, docType);
        return saleFileQueryService.get(p.getProductCode(), versionId);
    }

    public ActionResponse waive(String productId, SaleFileCommandRequest req) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("itemCode", requireItemCode(req));
        params.put("reason", req.getReason());
        params.put("approvalRef", req.getApprovalRef());
        return execute(productId, ProductActionCodeEnum.WAIVE_ATTACHMENT, req, params);
    }

    public ActionResponse verify(String productId, SaleFileCommandRequest req) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("itemCode", requireItemCode(req));
        params.put("fileId", req.getFileId());
        params.put("result", req.getResult());
        params.put("remark", req.getRemark());
        return execute(productId, ProductActionCodeEnum.VERIFY_ATTACHMENT, req, params);
    }

    // ==================== 内部 ====================

    private ActionResponse execute(String productId, ProductActionCodeEnum action,
                                   SaleFileCommandRequest req, Map<String, Object> params) {
        AurumProduct p = stateQueryService.load(productId);
        ActionRequest request = ActionRequest.builder()
                .productId(p.getProductCode())
                .expectedVersion(req.getExpectedVersion() != null ? req.getExpectedVersion() : p.getVersion())
                .idempotencyKey(req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()
                        ? req.getIdempotencyKey()
                        : "file-" + action.getCode() + "-" + UUID.randomUUID())
                .params(params)
                .reason(req.getReason())
                .build();
        return actionExecutor.execute(action, request);
    }

    private String requireItemCode(SaleFileCommandRequest req) {
        if (req.getItemCode() == null || req.getItemCode().isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", List.of(Map.of("fieldCode", "itemCode", "code", "REQUIRED"))));
        }
        return req.getItemCode();
    }

    private void fillFile(AurumSaleFile file, SaleFileCommandRequest req) {
        file.setFileName(req.getFileName());
        file.setFileUrl(req.getFileUrl());
        file.setFileSize(req.getFileSize());
        file.setMimeType(req.getMimeType());
        file.setFileHash(req.getFileHash());
        file.setGeneratedAt(now());
    }

    private String versionId(AurumProduct p, String requested) {
        return requested != null && !requested.isBlank() ? requested : p.getCurrentParamVersionId();
    }

    private List<AttachmentRuleConfig> rules(AurumProduct p) {
        List<AttachmentRuleConfig> rows = ruleConfigMapper.selectList(
                Wrappers.<AttachmentRuleConfig>lambdaQuery()
                        .eq(AttachmentRuleConfig::getProductType, stateQueryService.snapshotType(p))
                        .eq(AttachmentRuleConfig::getStatus, "ENABLED"));
        List<AttachmentRuleConfig> sorted = new ArrayList<>(rows);
        sorted.sort((a, b) -> Integer.compare(SaleFileQueryService.seqOf(a.getDocType()),
                SaleFileQueryService.seqOf(b.getDocType())));
        return sorted;
    }

    private AurumSaleFile find(String productCode, String versionId, String docType) {
        return saleFileMapper.selectOne(Wrappers.<AurumSaleFile>lambdaQuery()
                .eq(AurumSaleFile::getProductId, productCode)
                .eq(AurumSaleFile::getParamVersionId, versionId)
                .eq(AurumSaleFile::getFileType, docType)
                .last("limit 1"));
    }

    private Integer nextFileVersion(String productCode, String versionId, String docType) {
        Long count = saleFileMapper.selectCount(Wrappers.<AurumSaleFile>lambdaQuery()
                .eq(AurumSaleFile::getProductId, productCode)
                .eq(AurumSaleFile::getParamVersionId, versionId)
                .eq(AurumSaleFile::getFileType, docType));
        return count == null ? 1 : count.intValue() + 1;
    }

    private boolean isGenerated(String sourceMode) {
        return sourceMode == null || sourceMode.toUpperCase().startsWith("GENERATED");
    }

    private String now() {
        return LocalDateTime.now().format(TS);
    }
}
