package com.target.ufs.product.service.impl.doc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.doc.DocTemplateSaveReq;
import com.target.ufs.product.entity.catalog.AurumProductCatalog;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.doc.AurumDocTemplate;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.catalog.AurumProductCatalogMapper;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.mapper.doc.AurumDocTemplateMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.doc.DocTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DocTemplateServiceImpl implements DocTemplateService {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_DEPRECATED = "DEPRECATED";

    private final AurumDocTemplateMapper docTemplateMapper;
    private final AurumDictItemMapper dictItemMapper;
    private final AurumProductMapper productMapper;
    private final AurumProductCatalogMapper catalogMapper;

    @Override
    public Page<AurumDocTemplate> page(Integer pageNum, Integer pageSize, String docType,
                                       String businessLine, String status, String keyword) {
        Page<AurumDocTemplate> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumDocTemplate> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(docType), AurumDocTemplate::getDocType, docType)
                .eq(StringUtils.hasText(businessLine), AurumDocTemplate::getBusinessLine, businessLine)
                .eq(StringUtils.hasText(status), AurumDocTemplate::getStatus, status)
                .and(StringUtils.hasText(keyword), x -> x
                        .like(AurumDocTemplate::getTemplateName, keyword)
                        .or()
                        .like(AurumDocTemplate::getTemplateCode, keyword))
                .orderByDesc(AurumDocTemplate::getUpdatedAt);
        return docTemplateMapper.selectPage(page, w);
    }

    @Override
    public AurumDocTemplate detail(Long id) {
        AurumDocTemplate t = docTemplateMapper.selectById(id);
        if (t == null) throw new BizException(ErrorCodeEnum.DOC_TEMPLATE_NOT_AVAILABLE);
        return t;
    }

    @Override
    public List<AurumDictItem> docTypes() {
        return dictItemMapper.selectList(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, "DOC_TYPE")
                .eq(AurumDictItem::getEnabledFlag, BoolStrEnum.TRUE.getCode())
                .orderByAsc(AurumDictItem::getSortOrder));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(DocTemplateSaveReq req, Long operatorId) {
        Long dup = docTemplateMapper.selectCount(new LambdaQueryWrapper<AurumDocTemplate>()
                .eq(AurumDocTemplate::getTemplateCode, req.getTemplateCode()));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.TEMPLATE_CODE_DUPLICATE);

        AurumDocTemplate t = new AurumDocTemplate();
        t.setTemplateCode(req.getTemplateCode());
        t.setTemplateName(req.getTemplateName());
        t.setDocType(req.getDocType());
        t.setDocTypeLabel(labelOf(req.getDocType()));
        t.setBusinessLine(req.getBusinessLine());
        t.setProductType(req.getProductType());
        t.setTemplateVersion(StringUtils.hasText(req.getTemplateVersion()) ? req.getTemplateVersion() : "v1");
        t.setContent(req.getContent());
        t.setVariableMapping(req.getVariableMapping());
        t.setStatus(STATUS_DRAFT);
        docTemplateMapper.insert(t);
        return t.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DocTemplateSaveReq req, Long operatorId) {
        AurumDocTemplate t = detail(id);
        if (StringUtils.hasText(req.getTemplateCode()) && !req.getTemplateCode().equals(t.getTemplateCode())) {
            Long dup = docTemplateMapper.selectCount(new LambdaQueryWrapper<AurumDocTemplate>()
                    .eq(AurumDocTemplate::getTemplateCode, req.getTemplateCode())
                    .ne(AurumDocTemplate::getId, id));
            if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.TEMPLATE_CODE_DUPLICATE);
            t.setTemplateCode(req.getTemplateCode());
        }
        if (StringUtils.hasText(req.getTemplateName())) t.setTemplateName(req.getTemplateName());
        if (StringUtils.hasText(req.getDocType())) {
            t.setDocType(req.getDocType());
            t.setDocTypeLabel(labelOf(req.getDocType()));
        }
        if (req.getBusinessLine() != null) t.setBusinessLine(req.getBusinessLine());
        if (req.getProductType() != null) t.setProductType(req.getProductType());
        if (StringUtils.hasText(req.getTemplateVersion())) t.setTemplateVersion(req.getTemplateVersion());
        if (req.getContent() != null) t.setContent(req.getContent());
        if (req.getVariableMapping() != null) t.setVariableMapping(req.getVariableMapping());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        docTemplateMapper.updateById(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        detail(id);
        docTemplateMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id, Long operatorId) {
        AurumDocTemplate t = detail(id);
        t.setStatus(STATUS_PUBLISHED);
        t.setPublishedAt(ProductDateRangeUtils.nowStr());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        docTemplateMapper.updateById(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deprecate(Long id, Long operatorId) {
        AurumDocTemplate t = detail(id);
        t.setStatus(STATUS_DEPRECATED);
        t.setDeprecatedAt(ProductDateRangeUtils.nowStr());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        docTemplateMapper.updateById(t);
    }

    @Override
    public List<AurumDocTemplate> applicable(Long productId, String productType, String businessLine) {
        String pt = productType;
        String bl = businessLine;
        if (productId != null) {
            AurumProduct p = productMapper.selectById(productId);
            if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
            if (!StringUtils.hasText(pt)) pt = p.getProductType();
            if (!StringUtils.hasText(bl) && StringUtils.hasText(p.getProductCatalogId())) {
                AurumProductCatalog c = catalogMapper.selectById(p.getProductCatalogId());
                if (c != null) bl = c.getBusinessLine();
            }
        }
        final String fpt = pt;
        final String fbl = bl;
        List<AurumDocTemplate> list = docTemplateMapper.selectList(new LambdaQueryWrapper<AurumDocTemplate>()
                .eq(AurumDocTemplate::getStatus, STATUS_PUBLISHED)
                .orderByDesc(AurumDocTemplate::getPublishedAt));
        Map<String, AurumDocTemplate> best = new LinkedHashMap<>();
        for (AurumDocTemplate t : list) {
            if (StringUtils.hasText(fpt) && StringUtils.hasText(t.getProductType())
                    && !fpt.equals(t.getProductType())) continue;
            if (StringUtils.hasText(fbl) && StringUtils.hasText(t.getBusinessLine())
                    && !fbl.equals(t.getBusinessLine())) continue;
            AurumDocTemplate exists = best.get(t.getDocType());
            if (exists == null || compareVersion(t.getTemplateVersion(), exists.getTemplateVersion()) > 0) {
                best.put(t.getDocType(), t);
            }
        }
        return List.copyOf(best.values());
    }

    @Override
    public AurumDocTemplate requirePublished(String docType, String productType, String businessLine) {
        List<AurumDocTemplate> list = docTemplateMapper.selectList(new LambdaQueryWrapper<AurumDocTemplate>()
                .eq(AurumDocTemplate::getDocType, docType)
                .eq(AurumDocTemplate::getStatus, STATUS_PUBLISHED)
                .orderByDesc(AurumDocTemplate::getPublishedAt));
        if (list.isEmpty()) throw new BizException(ErrorCodeEnum.DOC_TEMPLATE_NOT_MATCHED);
        return list.stream()
                .filter(t -> !StringUtils.hasText(productType) || !StringUtils.hasText(t.getProductType())
                        || productType.equals(t.getProductType()))
                .filter(t -> !StringUtils.hasText(businessLine) || !StringUtils.hasText(t.getBusinessLine())
                        || businessLine.equals(t.getBusinessLine()))
                .max(Comparator.comparingInt(t -> versionNumber(t.getTemplateVersion())))
                .orElseThrow(() -> new BizException(ErrorCodeEnum.DOC_TEMPLATE_NOT_MATCHED));
    }

    private String labelOf(String docType) {
        if (!StringUtils.hasText(docType)) return null;
        AurumDictItem item = dictItemMapper.selectOne(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, "DOC_TYPE")
                .eq(AurumDictItem::getItemCode, docType)
                .last("LIMIT 1"));
        return item == null ? null : item.getItemLabel();
    }

    private int compareVersion(String a, String b) {
        return Integer.compare(versionNumber(a), versionNumber(b));
    }

    private int versionNumber(String v) {
        if (!StringUtils.hasText(v)) return 0;
        String digits = v.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
