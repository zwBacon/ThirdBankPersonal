package com.target.ufs.product.service.impl.template;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductCategoryEnum;
import com.target.ufs.product.common.enums.ProductStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.template.TemplateInstantiateRequest;
import com.target.ufs.product.dto.request.template.TemplateSaveRequest;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.template.AurumProductTemplate;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.template.AurumProductTemplateMapper;
import com.target.ufs.product.service.template.ProductTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
 import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
 import com.target.ufs.product.mapper.feature.DepositFeatureMapper;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductTemplateServiceImpl extends ServiceImpl<AurumProductTemplateMapper, AurumProductTemplate>
        implements ProductTemplateService {

    private final AurumProductMapper productMapper;
    private final ObjectMapper objectMapper;
    private final DepositFeatureMapper depositFeatureMapper;

    @Override
    public Page<AurumProductTemplate> pageTemplates(Integer pageNum, Integer pageSize,
                                                    String keyword, String productType, String status,String deleteFlag) {
        Page<AurumProductTemplate> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductTemplate> w = new LambdaQueryWrapper<>();
        w.and(StringUtils.hasText(keyword), x -> x
                .like(AurumProductTemplate::getTemplateCode, keyword)
                .or()
                .like(AurumProductTemplate::getTemplateName, keyword))
            .eq(StringUtils.hasText(productType), AurumProductTemplate::getProductType, productType)
            .eq(StringUtils.hasText(status), AurumProductTemplate::getStatus, status)
            .orderByDesc(AurumProductTemplate::getCreatedAt);
        return this.page(page, w);
    }

    @Override
    public AurumProductTemplate detail(Long id) {
        AurumProductTemplate t = this.getById(id);
        if (t == null) throw new BizException(ErrorCodeEnum.TEMPLATE_NOT_EXIST);
        return t;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TemplateSaveRequest req, Long operatorId) {
        Long dup = this.baseMapper.selectCount(
                new LambdaQueryWrapper<AurumProductTemplate>()
                        .eq(AurumProductTemplate::getTemplateCode, req.getTemplateCode()));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.TEMPLATE_CODE_DUPLICATE);

        AurumProductTemplate t = new AurumProductTemplate();
        t.setTemplateCode(req.getTemplateCode());
        t.setTemplateName(req.getTemplateName());
        t.setProductType(req.getProductType());
        t.setDescription(req.getDescription());
        t.setTags(req.getTags());
        t.setTemplateConfig(req.getTemplateConfig());
        t.setUsageCount("0");
        t.setSystemFlag(BoolStrEnum.FALSE.getCode());
        t.setCreatedBy(String.valueOf(operatorId));
        t.setCreatedAt(ProductDateRangeUtils.nowStr());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        t.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        t.setTemplateVersion(ProductConstants.INITIAL_STRING_VERSION);
        t.setStatus(ProductConstants.TEMPLATE_INIT_STATUS);

        this.save(t);
        return t.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TemplateSaveRequest req, Long operatorId) {
        AurumProductTemplate t = detail(id);
        if (BoolStrEnum.TRUE.getCode().equals(t.getSystemFlag())) {
            throw new BizException(ErrorCodeEnum.TEMPLATE_SYSTEM_CANNOT_UPDATE);
        }
        Long dup = this.baseMapper.selectCount(
                new LambdaQueryWrapper<AurumProductTemplate>()
                        .eq(AurumProductTemplate::getTemplateCode, req.getTemplateCode())
                        .ne(AurumProductTemplate::getId, id));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.TEMPLATE_CODE_DUPLICATE);

        t.setTemplateName(req.getTemplateName());
        t.setDescription(req.getDescription());
        t.setTags(req.getTags());
        t.setTemplateConfig(req.getTemplateConfig());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        this.updateById(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long operatorId) {
        AurumProductTemplate t = detail(id);
        if (BoolStrEnum.TRUE.getCode().equals(t.getSystemFlag())) {
            throw new BizException(ErrorCodeEnum.TEMPLATE_SYSTEM_CANNOT_DELETE);
        }
        this.removeById(id);
    }

    /** @deprecated v2.3.0 起前端改用 {@code POST /products + templateId}；本方法仅兼容旧调用方 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @Deprecated
    public Long instantiate(Long templateId, TemplateInstantiateRequest req, Long operatorId) {
        AurumProductTemplate t = detail(templateId);
        Long dup = productMapper.selectCount(
                new LambdaQueryWrapper<AurumProduct>().eq(AurumProduct::getProductCode, req.getProductCode()));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.PRODUCT_CODE_DUPLICATE);

        AurumProduct p = new AurumProduct();
        p.setProductCode(req.getProductCode());
        p.setProductName(req.getProductName());
        p.setProductType(t.getProductType());
        p.setProductStatus(ProductStatusEnum.DRAFT.getCode());
        // C 档：ProductCategoryEnum.DEPOSIT.getCode()
        p.setProductCategory(ProductCategoryEnum.DEPOSIT.getCode());
        p.setCurrencyCode(ProductConstants.DEFAULT_CURRENCY);
        p.setRiskLevel(ProductConstants.DEFAULT_RISK_LEVEL);
        p.setIsCapitalGuaranteed(BoolStrEnum.TRUE.getCode());
        p.setTemplateId(String.valueOf(templateId));
        p.setTemplateName(t.getTemplateName());

        // v2.0.0：termType / rateType / baseRate 下移到 feature_deposit
        String termType = null;
        String rateType = null;
        String baseRate = null;
        if (StringUtils.hasText(t.getTemplateConfig())) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> cfg = objectMapper.readValue(t.getTemplateConfig(), Map.class);
                if (cfg.get("termValue") != null) p.setTermValue(String.valueOf(cfg.get("termValue")));
                if (cfg.get("termUnit") != null) p.setTermUnit(String.valueOf(cfg.get("termUnit")));
                if (cfg.get("minAmount") != null) p.setMinAmount(String.valueOf(cfg.get("minAmount")));
                if (cfg.get("maxAmount") != null) p.setMaxAmount(String.valueOf(cfg.get("maxAmount")));
                if (cfg.get("termType") != null) termType = String.valueOf(cfg.get("termType"));
                if (cfg.get("rateType") != null) rateType = String.valueOf(cfg.get("rateType"));
                if (cfg.get("baseRate") != null) baseRate = String.valueOf(cfg.get("baseRate"));
            } catch (Exception ignored) {
            }
        }

        p.setCreatedBy(String.valueOf(operatorId));
        p.setCreatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());
        p.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        p.setVersion(ProductConstants.INITIAL_VERSION);
        productMapper.insert(p);

                // v2.0.0：创建 feature_deposit（承载 termType / rateType / baseRate；允许全为 null 时不建）
        if (termType != null || rateType != null || baseRate != null) {
            AurumProductFeatureDeposit d = new AurumProductFeatureDeposit();
            d.setProductId(String.valueOf(p.getId()));
            d.setDepositType(termType);
            d.setRateType(rateType);
            d.setExecRate(baseRate);
            d.setCreatedBy(String.valueOf(operatorId));
            d.setCreatedAt(ProductDateRangeUtils.nowStr());
            d.setUpdatedBy(String.valueOf(operatorId));
            d.setUpdatedAt(ProductDateRangeUtils.nowStr());
            d.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            d.setVersion(ProductConstants.INITIAL_VERSION);
            depositFeatureMapper.insert(d);
        }


        // 使用次数+1
        int usage = 0;
        try { usage = Integer.parseInt(t.getUsageCount()); } catch (Exception ignored) {}
        t.setUsageCount(String.valueOf(usage + 1));
        this.updateById(t);
        return p.getId();
    }
}
