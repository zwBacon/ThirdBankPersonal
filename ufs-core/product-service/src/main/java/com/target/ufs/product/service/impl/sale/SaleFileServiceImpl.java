package com.target.ufs.product.service.impl.sale;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.sale.SaleFileUploadReq;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.doc.AurumDocTemplate;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.mapper.doc.AurumDocTemplateMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.doc.DocTemplateService;
import com.target.ufs.product.service.sale.SaleFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleFileServiceImpl implements SaleFileService {

    private static final String SOURCE_UPLOADED = "UPLOADED";
    private static final String SOURCE_GENERATED = "GENERATED";

    private final AurumSaleFileMapper saleFileMapper;
    private final AurumDictItemMapper dictItemMapper;
    private final AurumProductMapper productMapper;
    private final AurumDocTemplateMapper docTemplateMapper;
    private final DocTemplateService docTemplateService;
    private final ProductBizProperties bizProps;

    @Override
    public Page<AurumSaleFile> page(Integer pageNum, Integer pageSize, String productId,
                                    String fileType, String source, String completenessFlag) {
        Page<AurumSaleFile> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumSaleFile> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(productId), AurumSaleFile::getProductId, productId)
                .eq(StringUtils.hasText(fileType), AurumSaleFile::getFileType, fileType)
                .eq(StringUtils.hasText(source), AurumSaleFile::getSource, source)
                .eq(StringUtils.hasText(completenessFlag), AurumSaleFile::getCompletenessFlag, completenessFlag)
                .orderByDesc(AurumSaleFile::getCreatedAt);
        Page<AurumSaleFile> result = saleFileMapper.selectPage(page, w);
        fillLabels(result.getRecords());
        return result;
    }

    @Override
    public List<AurumSaleFile> listByProduct(Long productId) {
        List<AurumSaleFile> list = saleFileMapper.selectList(new LambdaQueryWrapper<AurumSaleFile>()
                .eq(AurumSaleFile::getProductId, String.valueOf(productId))
                .orderByAsc(AurumSaleFile::getFileType));
        fillLabels(list);
        return list;
    }

    @Override
    public AurumSaleFile get(Long id) {
        AurumSaleFile f = saleFileMapper.selectById(id);
        if (f == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        fillLabels(List.of(f));
        return f;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long upload(SaleFileUploadReq req, Long operatorId) {
        requireProduct(req.getProductId());
        requireDocType(req.getFileType());
        AurumSaleFile f = new AurumSaleFile();
        f.setProductId(req.getProductId());
        f.setFileType(req.getFileType());
        f.setFileUrl(req.getFileUrl());
        f.setFileName(req.getFileName());
        f.setFileSize(req.getFileSize());
        f.setSource(SOURCE_UPLOADED);
        f.setCompletenessFlag(BoolStrEnum.FALSE.getCode());
        saleFileMapper.insert(f);
        refreshCompletenessFlags(Long.valueOf(req.getProductId()));
        return f.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AurumSaleFile generate(Long productId, String docType, Long templateId, Long operatorId) {
        AurumProduct p = requireProduct(String.valueOf(productId));
        String type = StringUtils.hasText(docType) ? docType : "DOC_SPEC";
        AurumDocTemplate template = resolveTemplate(type, templateId, p);

        String fileName = template.getTemplateName() + "_" + p.getProductName() + ".html";
        String content = render(template.getContent(), p);
        String fileUrl = writeGeneratedFile(productId, type, fileName, content);

        AurumSaleFile f = new AurumSaleFile();
        f.setProductId(String.valueOf(productId));
        f.setFileType(type);
        f.setFileName(fileName);
        f.setFileUrl(fileUrl);
        f.setFileSize(formatSize(content.getBytes(StandardCharsets.UTF_8).length));
        f.setMimeType("text/html");
        f.setSource(SOURCE_GENERATED);
        f.setTemplateId(String.valueOf(template.getId()));
        f.setTemplateVersion(template.getTemplateVersion());
        f.setGeneratedBy(String.valueOf(operatorId));
        f.setGeneratedAt(ProductDateRangeUtils.nowStr());
        f.setCompletenessFlag(BoolStrEnum.FALSE.getCode());
        saleFileMapper.insert(f);
        refreshCompletenessFlags(productId);
        return f;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AurumSaleFile regenerate(Long id, Long templateId, Long operatorId) {
        AurumSaleFile exists = saleFileMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        AurumProduct p = requireProduct(exists.getProductId());
        AurumDocTemplate template = resolveTemplate(exists.getFileType(), templateId, p);

        String fileName = template.getTemplateName() + "_" + p.getProductName() + ".html";
        String content = render(template.getContent(), p);
        String fileUrl = writeGeneratedFile(p.getId(), exists.getFileType(), fileName, content);

        exists.setFileName(fileName);
        exists.setFileUrl(fileUrl);
        exists.setFileSize(formatSize(content.getBytes(StandardCharsets.UTF_8).length));
        exists.setSource(SOURCE_GENERATED);
        exists.setTemplateId(String.valueOf(template.getId()));
        exists.setTemplateVersion(template.getTemplateVersion());
        exists.setGeneratedBy(String.valueOf(operatorId));
        exists.setGeneratedAt(ProductDateRangeUtils.nowStr());
        exists.setCompletenessFlag(BoolStrEnum.FALSE.getCode());
        saleFileMapper.updateById(exists);
        refreshCompletenessFlags(p.getId());
        return exists;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumSaleFile exists = saleFileMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        saleFileMapper.deleteById(id);
        refreshCompletenessFlags(Long.valueOf(exists.getProductId()));
    }

    @Override
    public CompletenessResult checkCompleteness(Long productId) {
        requireProduct(String.valueOf(productId));
        List<AurumDictItem> types = requiredDocTypes();
        Set<String> existing = saleFileMapper.selectList(new LambdaQueryWrapper<AurumSaleFile>()
                        .eq(AurumSaleFile::getProductId, String.valueOf(productId)))
                .stream()
                .map(AurumSaleFile::getFileType)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        List<String> missing = types.stream()
                .filter(t -> !existing.contains(t.getItemCode()))
                .map(AurumDictItem::getItemLabel)
                .toList();
        return new CompletenessResult(missing.isEmpty(), missing);
    }

    @Override
    public void assertComplete(Long productId) {
        CompletenessResult r = checkCompleteness(productId);
        if (!r.complete()) {
            throw new BizException(ErrorCodeEnum.SALE_FILE_INCOMPLETE, String.join("、", r.missingFiles()));
        }
    }

    // ==================== 私有 ====================

    private void refreshCompletenessFlags(Long productId) {
        CompletenessResult r = checkCompleteness(productId);
        String now = ProductDateRangeUtils.nowStr();
        List<AurumSaleFile> files = saleFileMapper.selectList(new LambdaQueryWrapper<AurumSaleFile>()
                .eq(AurumSaleFile::getProductId, String.valueOf(productId)));
        for (AurumSaleFile f : files) {
            f.setCompletenessFlag(r.complete() ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
            f.setCompletenessCheckedAt(now);
            saleFileMapper.updateById(f);
        }
    }

    private AurumProduct requireProduct(String productId) {
        if (!StringUtils.hasText(productId)) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        AurumProduct p = productMapper.selectById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        return p;
    }

    private void requireDocType(String fileType) {
        if (!StringUtils.hasText(fileType)) throw new BizException(ErrorCodeEnum.FILE_TYPE_OR_SIZE_INVALID);
        Long count = dictItemMapper.selectCount(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, "DOC_TYPE")
                .eq(AurumDictItem::getItemCode, fileType));
        if (count == null || count == 0) {
            throw new BizException(ErrorCodeEnum.FILE_TYPE_OR_SIZE_INVALID);
        }
    }

    private List<AurumDictItem> requiredDocTypes() {
        return dictItemMapper.selectList(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, "DOC_TYPE")
                .eq(AurumDictItem::getEnabledFlag, BoolStrEnum.TRUE.getCode())
                .orderByAsc(AurumDictItem::getSortOrder));
    }

    private void fillLabels(List<AurumSaleFile> files) {
        if (files == null || files.isEmpty()) return;
        Map<String, String> labels = requiredDocTypes().stream()
                .collect(Collectors.toMap(AurumDictItem::getItemCode, AurumDictItem::getItemLabel, (a, b) -> a,
                        LinkedHashMap::new));
        for (AurumSaleFile f : files) {
            f.setFileTypeLabel(labels.get(f.getFileType()));
        }
    }

    private AurumDocTemplate resolveTemplate(String docType, Long templateId, AurumProduct p) {
        if (templateId != null) {
            AurumDocTemplate t = docTemplateMapper.selectById(templateId);
            if (t == null || !"PUBLISHED".equals(t.getStatus())) {
                throw new BizException(ErrorCodeEnum.DOC_TEMPLATE_NOT_AVAILABLE);
            }
            return t;
        }
        return docTemplateService.requirePublished(docType, p.getProductType(), null);
    }

    private String render(String content, AurumProduct p) {
        String body = content == null ? "" : content;
        List<Map.Entry<String, String>> vars = new ArrayList<>();
        vars.add(Map.entry("productName", nvl(p.getProductName())));
        vars.add(Map.entry("productCode", nvl(p.getProductCode())));
        vars.add(Map.entry("productShortName", nvl(p.getProductShortName())));
        vars.add(Map.entry("riskLevel", nvl(p.getRiskLevel())));
        vars.add(Map.entry("termValue", nvl(p.getTermValue())));
        vars.add(Map.entry("termUnit", nvl(p.getTermUnit())));
        vars.add(Map.entry("minAmount", nvl(p.getMinAmount())));
        vars.add(Map.entry("currencyCode", nvl(p.getCurrencyCode())));
        for (Map.Entry<String, String> e : vars) {
            body = body.replace("${" + e.getKey() + "}", e.getValue());
        }
        return body;
    }

    private String writeGeneratedFile(Long productId, String docType, String fileName, String content) {
        try {
            Path dir = Paths.get(bizProps.getUploadDir(), "generated", String.valueOf(productId));
            Files.createDirectories(dir);
            String stored = docType + "_" + System.currentTimeMillis() + ".html";
            Files.writeString(dir.resolve(stored), content == null ? "" : content, StandardCharsets.UTF_8);
            return "/files/generated/" + productId + "/" + stored;
        } catch (IOException e) {
            throw new BizException(ErrorCodeEnum.SYSTEM_ERROR);
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format("%.1f KB", kb);
        return String.format("%.1f MB", kb / 1024.0);
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }
}
