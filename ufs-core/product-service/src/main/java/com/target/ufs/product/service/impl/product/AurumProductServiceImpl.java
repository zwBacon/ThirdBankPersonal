package com.target.ufs.product.service.impl.product;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.util.DateTimeUtils;
import com.target.ufs.common.infra.cache.CacheService;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.constants.CacheNames;
import com.target.ufs.product.common.constants.FilePaths;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.ActionTypeEnum;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BizTypeEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ChannelStatusEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;
import com.target.ufs.product.common.enums.ProductCategoryEnum;
import com.target.ufs.product.common.enums.ProductCopyScopeEnum;
import com.target.ufs.product.common.enums.ProductStatusEnum;
import com.target.ufs.product.common.statemachine.ProductStatusMachine;
import com.target.ufs.product.common.statemachine.ProductThreeStateMachine;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.DataPermissionInterceptor;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.converter.BizFeatureConverter;
import com.target.ufs.product.converter.ComplianceFeatureConverter;
import com.target.ufs.product.converter.DepositFeatureConverter;
import com.target.ufs.product.converter.IssuerFeatureConverter;
import com.target.ufs.product.dto.request.feature.FeatureSetsUpdateReq;
import com.target.ufs.product.dto.request.approval.ApprovalSubmitRequest;
import com.target.ufs.product.dto.request.product.CheckApprovalReq;
import com.target.ufs.product.dto.request.product.ProductCopyRequest;
import com.target.ufs.product.dto.request.product.ProductCreateRequest;
import com.target.ufs.product.dto.request.product.ProductExportRequest;
import com.target.ufs.product.dto.request.product.ProductPageRequest;
import com.target.ufs.product.dto.request.product.ProductSaveAsTemplateRequest;
import com.target.ufs.product.dto.request.product.ProductUpdateRequest;
import com.target.ufs.product.dto.request.shelf.ShelfCreateRequest;
import com.target.ufs.product.dto.response.feature.FeatureSetsVO;
import com.target.ufs.product.dto.response.param.ProductParamVO;
import com.target.ufs.product.dto.response.product.AllowedActionsResp;
import com.target.ufs.product.dto.response.product.CheckApprovalResp;
import com.target.ufs.product.dto.response.product.NextCodeResp;
import com.target.ufs.product.dto.response.product.ProductBasicVO;
import com.target.ufs.product.dto.response.product.ProductFullDetailVO;
import com.target.ufs.product.dto.response.product.ProductStatusCountVO;
import com.target.ufs.product.entity.catalog.AurumProductCatalog;
import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import com.target.ufs.product.entity.fee.AurumProductFeeCap;
import com.target.ufs.product.entity.fee.AurumProductFeeItem;
import com.target.ufs.product.entity.fee.AurumProductFeeWaiver;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.entity.param.AurumProductParam;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.rate.AurumProductRateConfig;
import com.target.ufs.product.entity.rate.AurumProductRateStrategy;
import com.target.ufs.product.entity.rate.AurumProductRateTier;
import com.target.ufs.product.entity.shelf.AurumProductShelfLog;
import com.target.ufs.product.entity.template.AurumProductTemplate;
import com.target.ufs.product.entity.version.AurumProductVersion;
import com.target.ufs.product.featureconfig.FeatureConfig;
import com.target.ufs.product.featureconfig.FieldValidation;
import com.target.ufs.product.featureconfig.FieldWhitelistFilter;
import com.target.ufs.product.featureconfig.ProductFeatureConfig;
import com.target.ufs.product.featureconfig.ProductFieldConfig;
import com.target.ufs.product.featureconfig.SchemaRegistry;
import com.target.ufs.product.mapper.feature.BizFeatureMapper;
import com.target.ufs.product.mapper.feature.ComplianceFeatureMapper;
import com.target.ufs.product.mapper.feature.DepositFeatureMapper;
import com.target.ufs.product.mapper.feature.IssuerFeatureMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeCapMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeItemMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeWaiverMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.lifecycle.AurumProductLifecycleMapper;
import com.target.ufs.product.mapper.param.AurumProductParamMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.rate.AurumProductRateConfigMapper;
import com.target.ufs.product.mapper.rate.AurumProductRateStrategyMapper;
import com.target.ufs.product.mapper.rate.AurumProductRateTierMapper;
import com.target.ufs.product.mapper.shelf.AurumProductShelfLogMapper;
import com.target.ufs.product.mapper.template.AurumProductTemplateMapper;
import com.target.ufs.product.mapper.version.AurumProductVersionMapper;
import com.target.ufs.product.service.approval.ApprovalFlowService;
import com.target.ufs.product.service.approval.ApprovalService;
import com.target.ufs.product.service.audit.AuditLogService;
import com.target.ufs.product.service.catalog.ProductCatalogService;
import com.target.ufs.product.service.feature.FeatureSetService;
import com.target.ufs.product.service.product.AurumProductService;
import com.target.ufs.product.service.product.ProductStateService;
import com.target.ufs.product.service.product.ProductTypeFieldValidator;
import com.target.ufs.product.service.sale.SaleFileService;
import com.target.ufs.product.service.shelf.ProductShelfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品 Service 实现（v2.0.0 重构）。
 *
 * <p><b>本文件覆盖 8 条核心链路</b>（PRODUCT_BACKEND v2.0.1 §11）：</p>
 * <ol>
 *   <li>{@link #createProduct} —— §11.1（白名单 + next-code 校验 + 4 特性集 + 数据权限）</li>
 *   <li>{@link #updateProduct} —— §11.2（白名单 + 乐观锁 + 数据权限）</li>
 *   <li>{@link #getFeatureConfig} —— §11.3（委托 ProductFeatureConfig）</li>
 *   <li>{@link #getAllowedActions} —— §11.4（状态机驱动）</li>
 *   <li>{@link #checkApproval} —— §11.5（保存前审批检查）</li>
 *   <li>{@link #deleteProduct} —— §11.7（级联软删 6 表）</li>
 *   <li>{@link #copyProduct} —— §11.8（copyScope=ALL/BASIC_ONLY 分支）</li>
 *   <li>{@link #getFullDetail} —— §7.4（扩 9 段）</li>
 * </ol>
 *
 * <p><b>拆分说明</b>：本 ServiceImpl 因方法众多，单文件拆两段输出；
 * 段 1 = imports + 依赖 + pageProducts + getProductDetail + createProduct + updateProduct + getFullDetail + 2 个私有辅助；
 * 段 2 = deleteProduct + copyProduct + featureSets + 状态机 + 审批 + 模板 + 批量 + 导出 + 统计 + 其余辅助。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AurumProductServiceImpl extends ServiceImpl<AurumProductMapper, AurumProduct>
    implements AurumProductService {

    private final AurumProductParamMapper paramMapper;
    private final AurumProductIssueMapper issueMapper;
    private final AurumProductShelfLogMapper shelfLogMapper;
    private final AurumProductRateConfigMapper rateConfigMapper;
    private final AurumProductRateTierMapper rateTierMapper;
    private final AurumProductRateStrategyMapper rateStrategyMapper;
    private final AurumProductFeeItemMapper feeItemMapper;
    private final AurumProductFeeWaiverMapper feeWaiverMapper;
    private final AurumProductFeeCapMapper feeCapMapper;
    private final AurumProductTemplateMapper templateMapper;
    private final AurumProductVersionMapper versionMapper;
    private final AurumProductLifecycleMapper lifecycleMapper;

    private final BizFeatureMapper bizFeatureMapper;
    private final IssuerFeatureMapper issuerFeatureMapper;
    private final ComplianceFeatureMapper complianceFeatureMapper;
    private final DepositFeatureMapper depositFeatureMapper;

    private final BizFeatureConverter bizConverter;
    private final IssuerFeatureConverter issuerConverter;
    private final ComplianceFeatureConverter complianceConverter;
    private final DepositFeatureConverter depositConverter;

    private final ProductFeatureConfig productFeatureConfig;
    private final FieldWhitelistFilter whitelistFilter;
    private final DataPermissionInterceptor dataPermissionInterceptor;
    private final ProductCodeService productCodeService;
    private final FeatureSetService featureSetService;

    private final ProductShelfService productShelfService;
    private final AuditLogService auditLogService;

    private final CacheService cacheService;
    private final ProductBizProperties bizProps;
    private final ObjectMapper objectMapper;
    private final UserContext userContext;

    private final ApprovalService approvalService;
    private final ApprovalFlowService approvalFlowService;
    private final com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper approvalInstanceMapper;

    // v2.1 三维状态 / 目录 / 销售文件
    private final ProductStateService productStateService;
    private final ProductCatalogService productCatalogService;
    private final SaleFileService saleFileService;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    /* ==================== 3.1.1 分页（v2.0.0：+ 数据权限过滤） ==================== */

    @Override
    public Page<AurumProduct> pageProducts(ProductPageRequest req) {
        return queryProducts(req, false);
    }

    @Override
    public Page<AurumProduct> pageDrafts(ProductPageRequest req) {
        return queryProducts(req, true);
    }

    /**
     * 产品分页查询（台账 / 草稿箱共用）。
     *
     * @param draftOnly true=仅返回草稿（product_status=DRAFT）；false=返回全部
     */
    private Page<AurumProduct> queryProducts(ProductPageRequest req, boolean draftOnly) {
        Page<AurumProduct> page = new Page<>(req.getPageNum(), req.getPageSize());
        LambdaQueryWrapper<AurumProduct> w = new LambdaQueryWrapper<>();
        // 关键词：产品名称 / 产品编码 模糊匹配（与台账搜索框提示保持一致）
        if (StringUtils.hasText(req.getProductName())) {
            w.and(x -> x.like(AurumProduct::getProductName, req.getProductName())
                .or().like(AurumProduct::getProductCode, req.getProductName()));
        }
        w.eq(StringUtils.hasText(req.getProductStatus()), AurumProduct::getProductStatus, req.getProductStatus())
            .eq(draftOnly, AurumProduct::getProductStatus, ProductStatusEnum.DRAFT.getCode())
            .eq(StringUtils.hasText(req.getProductType()), AurumProduct::getProductType, req.getProductType())
            .eq(StringUtils.hasText(req.getCurrencyCode()), AurumProduct::getCurrencyCode, req.getCurrencyCode())
            .eq(StringUtils.hasText(req.getProductCode()), AurumProduct::getProductCode, req.getProductCode())
            .eq(StringUtils.hasText(req.getRiskLevel()), AurumProduct::getRiskLevel, req.getRiskLevel())
            .eq(StringUtils.hasText(req.getTermUnit()), AurumProduct::getTermUnit, req.getTermUnit())
            .eq(StringUtils.hasText(req.getSalesRegion()), AurumProduct::getSalesRegion, req.getSalesRegion())
            .eq(StringUtils.hasText(req.getCustomerSegment()), AurumProduct::getCustomerSegment, req.getCustomerSegment())
            .ge(StringUtils.hasText(req.getMinAmountMin()), AurumProduct::getMinAmount, req.getMinAmountMin())
            .le(StringUtils.hasText(req.getMinAmountMax()), AurumProduct::getMinAmount, req.getMinAmountMax())
            .ge(StringUtils.hasText(req.getUpdatedAtStart()), AurumProduct::getUpdatedAt,
                ProductDateRangeUtils.toDayStart(req.getUpdatedAtStart()))
            .le(StringUtils.hasText(req.getUpdatedAtEnd()), AurumProduct::getUpdatedAt,
                ProductDateRangeUtils.toDayEnd(req.getUpdatedAtEnd()))
            // v2.1 三维筛选
            .eq(StringUtils.hasText(req.getLifecycleStage()), AurumProduct::getLifecycleStage,
                req.getLifecycleStage())
            .eq(StringUtils.hasText(req.getApprovalStatus()), AurumProduct::getApprovalStatus,
                req.getApprovalStatus())
            .eq(StringUtils.hasText(req.getChannelStatus()), AurumProduct::getChannelStatus,
                req.getChannelStatus())
            .orderByDesc(AurumProduct::getLastOperatedAt)
            .orderByDesc(AurumProduct::getUpdatedAt);
        // 目录筛选：含自身及全部子孙目录
        Set<String> catalogIds = productCatalogService.selfAndDescendantIds(req.getProductCatalogId());
        if (!catalogIds.isEmpty()) {
            w.in(AurumProduct::getProductCatalogId, catalogIds);
        }
        // v2.0.0：数据权限（默认按当前用户机构过滤，除非 crossOrg=true 且有权限）
        dataPermissionInterceptor.applyOrgFilter(w, false);
        Page<AurumProduct> result = this.page(page, w);
        Map<String, String> paths = productCatalogService.pathNames(
            result.getRecords().stream().map(AurumProduct::getProductCatalogId)
                .filter(StringUtils::hasText).collect(Collectors.toSet()));
        result.getRecords().forEach(p -> p.setProductCatalogName(paths.get(p.getProductCatalogId())));
        return result;
    }

    /* ==================== 3.1.2 详情（v2.0.0：+ 数据权限） ==================== */

    @Override
    @Cacheable(value = CacheNames.PRODUCT_DETAIL, key = "#id", unless = "#result == null")
    public AurumProduct getProductDetail(Long id) {
        AurumProduct p = this.getById(id);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(id, p.getOwnerOrgCode());
        return p;
    }

    /* ==================== 3.1.4 新增（§11.1 完整落地） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProduct(ProductCreateRequest req, Long operatorId) {
        return createProduct(req, operatorId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProduct(ProductCreateRequest req, Long operatorId, boolean draft) {
        // ⓪ 草稿同样需要产品编码：缺失时自动生成并预占，保证编码已落库可续编
        if (!StringUtils.hasText(req.getProductCode())) {
            if (!StringUtils.hasText(req.getProductType())) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "请先选择产品类型，以便生成产品编码");
            }
            req.setProductCode(productCodeService.generate(req.getProductType(), true).getCode());
        }

        // ① 字段白名单校验（P0-1：静默丢弃）
        Set<String> whitelist = productFeatureConfig.getFieldWhitelist(req.getProductType());
        Map<String, Object> filtered = whitelistFilter.apply(req, whitelist);

        // ② 预占校验（只校验不释放：产品落库成功后才释放，失败不白白消耗编码）
        productCodeService.assertReserved(req.getProductCode());

        // ③ 产品编码唯一性兜底（防止绕过 next-code 直接 POST）
        Long dup = this.baseMapper.selectCount(
            new LambdaQueryWrapper<AurumProduct>()
                .eq(AurumProduct::getProductCode, req.getProductCode()));
        if (dup != null && dup > 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_DUPLICATE);
        }

        // ④' 校验：草稿仅校验已填字段格式；正式提交走全量校验
        if (draft) {
            ProductTypeFieldValidator.validateDraft(req);
        } else {
            ProductTypeFieldValidator.validate(req);
        }

        // ⑤ 构建主表 Entity（v2.0.0 38 字段 + v2.4/v2.6 新建页字段）
        AurumProduct p = new AurumProduct();
        p.setProductCode(req.getProductCode());
        p.setProductType(req.getProductType());
        p.setProductCategory(defaultIfBlank(req.getProductCategory(), ProductCategoryEnum.DEPOSIT.getCode()));
        p.setProductStatus(ProductStatusEnum.DRAFT.getCode());
        applyFormFields(p, req, filtered, true);

        // ============ v2.4 附件 3 的 40 个字段（按白名单过滤后写入） ============
        p.setProductDesc(str(filtered.get("productDesc")));
        p.setProductTags(str(filtered.get("productTags")));
        p.setCoDept(str(filtered.get("coDept")));
        p.setTemplateSource(str(filtered.get("templateSource")));
        p.setTemplateVersion(str(filtered.get("templateVersion")));

        p.setAdmissionCustomerType(str(filtered.get("admissionCustomerType")));
        p.setAdmissionCustomerSubtype(str(filtered.get("admissionCustomerSubtype")));
        p.setAdmissionRegion(str(filtered.get("admissionRegion")));
        p.setAdmissionChannel(str(filtered.get("admissionChannel")));

        p.setTermTierRangeAdmission(str(filtered.get("termTierRangeAdmission")));
        p.setNoticeTermRange(str(filtered.get("noticeTermRange")));
        p.setSubscriptionThresholdCaliber(str(filtered.get("subscriptionThresholdCaliber")));
        p.setIsTrueStructure(str(filtered.get("isTrueStructure")));
        p.setUnderlyingCategoryAdmission(str(filtered.get("underlyingCategoryAdmission")));
        p.setAgreementObjectSubtype(str(filtered.get("agreementObjectSubtype")));
        p.setInvolveForeignCurrency(str(filtered.get("involveForeignCurrency")));
        p.setStrategicPosition(str(filtered.get("strategicPosition")));

        p.setTargetCustomerDesc(str(filtered.get("targetCustomerDesc")));
        p.setAllowMinor(str(filtered.get("allowMinor")));
        p.setAllowForeignPerson(str(filtered.get("allowForeignPerson")));
        p.setAllowAgent(str(filtered.get("allowAgent")));
        p.setSuitabilityRule(str(filtered.get("suitabilityRule")));
        p.setSetCoolingPeriod(str(filtered.get("setCoolingPeriod")));
        p.setInvestorSuitabilityMatchRule(str(filtered.get("investorSuitabilityMatchRule")));
        p.setAllowInstitution(str(filtered.get("allowInstitution")));
        p.setInvitationOnly(str(filtered.get("invitationOnly")));
        p.setDisclosureDocTypes(str(filtered.get("disclosureDocTypes")));

        p.setRollingIssue(str(filtered.get("rollingIssue")));
        p.setRollingCycle(str(filtered.get("rollingCycle")));
        p.setMultiTermIssue(str(filtered.get("multiTermIssue")));
        p.setDocTemplateMatchMode(str(filtered.get("docTemplateMatchMode")));
        p.setDocTemplateScopeConfirm(str(filtered.get("docTemplateScopeConfirm")));
        p.setAttachmentGenStrategy(str(filtered.get("attachmentGenStrategy")));
        p.setNeedExternalLegalOpinion(str(filtered.get("needExternalLegalOpinion")));
        p.setNeedTestReport(str(filtered.get("needTestReport")));
        p.setApprovalRouteTemplate(str(filtered.get("approvalRouteTemplate")));
        p.setUrgency(str(filtered.get("urgency")));

        p.setDepositInsurance(str(filtered.get("depositInsurance")));
        p.setRiskLevelPrelim(str(filtered.get("riskLevelPrelim")));
        p.setAmlRiskLevel(str(filtered.get("amlRiskLevel")));
        p.setInvolveDerivative(str(filtered.get("involveDerivative")));
        p.setCrossBorderFx(str(filtered.get("crossBorderFx")));
        p.setRegulatoryReporting(str(filtered.get("regulatoryReporting")));
        p.setComplianceOpinionSummary(str(filtered.get("complianceOpinionSummary")));

        // 计划发行规模 / 额度控制（金额 String 转 numeric）
        p.setPlannedIssueScale(str(filtered.get("plannedIssueScale")));
        p.setQuotaControl(defaultIfBlank(str(filtered.get("quotaControl")), BoolStrEnum.TRUE.getCode()));

        // v2.3.0 模板实例化改造：前端通过 POST /products 传 templateId
        AurumProductTemplate templateForUse = null;
        String templateIdRaw = req.getTemplateId();
        if (StringUtils.hasText(templateIdRaw)) {
            Long tplId;
            try {
                tplId = Long.valueOf(templateIdRaw.trim());
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCodeEnum.TEMPLATE_NOT_EXIST);
            }
            templateForUse = templateMapper.selectById(tplId);
            if (templateForUse == null) {
                throw new BizException(ErrorCodeEnum.TEMPLATE_NOT_EXIST);
            }
            p.setTemplateId(String.valueOf(tplId));
            p.setTemplateName(templateForUse.getTemplateName());
        } else {
            p.setTemplateId(null);
            p.setTemplateName(null);
        }

        // v2.0.0 数据权限：归属机构 = 当前操作人机构
        String orgCode = userContext.getOrgCode();
        p.setOwnerOrgCode(orgCode == null ? "ORG-HQ" : orgCode);
        p.setOwnerDeptCode(orgCode == null ? "DEPT-PROD" : orgCode);

        // v2.1 目录必填（启用叶子节点）+ 三维状态初始
        if (StringUtils.hasText(req.getProductCatalogId())) {
            AurumProductCatalog catalog = productCatalogService.requireLeafEnabled(req.getProductCatalogId());
            p.setProductCatalogId(req.getProductCatalogId());
            p.setProductTypeSnapshot(catalog.getProductTypeMapping());
        } else {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "请选择产品目录");
        }
        p.setLifecycleStage(LifecycleStageEnum.RESEARCH_ADMISSION.getCode());
        p.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        p.setChannelStatus(ChannelStatusEnum.NOT_LISTED.getCode());
        p.setBlockingNode(com.target.ufs.product.common.constants.ProductStateConstants.BLOCKING_RESEARCH_APPROVAL);
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());

        // 审计字段由 MyMetaObjectHandler 自动填充
        try {
            this.save(p);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 唯一索引兜底（uk_aurum_product_code）：并发生成相同编码时的最后防线
            log.error("[createProduct] 产品编码唯一索引冲突：code={}, operator={}",
                req.getProductCode(), operatorId);
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_DUPLICATE);
        }
        Long productId = p.getId();

        // ⑥ 事务内插入 4 特性集（P0-5：允许部分缺失）
        AurumProductFeatureBiz biz = null;
        AurumProductFeatureIssuer issuer = null;
        AurumProductFeatureCompliance compliance = null;
        AurumProductFeatureDeposit deposit = null;
        if (req.getBiz() != null) {
            biz = bizConverter.toEntity(req.getBiz());
        }
        if (req.getIssuer() != null) {
            issuer = issuerConverter.toEntity(req.getIssuer());
        }
        if (req.getCompliance() != null) {
            compliance = complianceConverter.toEntity(req.getCompliance());
        }
        if (req.getDeposit() != null) {
            deposit = depositConverter.toEntity(req.getDeposit());
        }
        featureSetService.saveFeatureSets(productId, operatorId, biz, issuer, compliance, deposit);

        // v2.3.0：模板使用次数 +1（事务内；re-select 避免乐观锁误伤）
        if (templateForUse != null) {
            AurumProductTemplate tpl = templateMapper.selectById(templateForUse.getId());
            if (tpl != null) {
                int usage = 0;
                try {
                    usage = Integer.parseInt(tpl.getUsageCount());
                } catch (Exception ignored) {
                }
                tpl.setUsageCount(String.valueOf(usage + 1));
                tpl.setUpdatedBy(String.valueOf(operatorId));
                tpl.setUpdatedAt(ProductDateRangeUtils.nowStr());
                templateMapper.updateById(tpl);
            }
        }


        // ⑦ 审计追加
        auditLogService.appendCreate(ProductConstants.BIZ_TYPE_PRODUCT, String.valueOf(productId),
            String.valueOf(operatorId), ProductDateRangeUtils.nowStr(),
            "创建产品：" + req.getProductCode() + " / " + req.getProductName()
                + (templateForUse != null ? "（模板：" + templateForUse.getTemplateCode() + "）" : ""));

        // ⑧ 清缓存
        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(productId));
        cacheService.evict(CacheNames.FEATURE_SET, productId + ":ALL");

        // ⑨ 产品创建成功后释放编码预占（事务提交后执行；失败回滚则保留预占）
        releaseCodeAfterCommit(req.getProductCode());

        return productId;
    }

    /**
     * 主表可编辑字段映射（新建 / 保存草稿共用）。
     *
     * <p>仅映射“新建产品页”字段；产品编码、类型、状态、目录、归属机构等由调用方决定。</p>
     *
     * @param applyDefaults 是否补建默认值：新建=true；保存草稿=false（未填字段保持库内原值）
     */
    private void applyFormFields(AurumProduct p, ProductCreateRequest req,
                                 Map<String, Object> filtered, boolean applyDefaults) {
        // ============ 基础字段 ============
        p.setProductName(req.getProductName());
        p.setProductShortName(req.getProductShortName());
        p.setProductNameEn(req.getProductNameEn());
        p.setCurrencyCode(withDefault(applyDefaults, req.getCurrencyCode(), ProductConstants.DEFAULT_CURRENCY));
        p.setSuitCurrency(withDefault(applyDefaults, req.getSuitCurrency(), ProductConstants.DEFAULT_CURRENCY));
        p.setSalesRegion(req.getSalesRegion());
        p.setCustomerSegment(req.getCustomerSegment());
        p.setRiskLevel(withDefault(applyDefaults, req.getRiskLevel(), ProductConstants.DEFAULT_RISK_LEVEL));
        p.setIsCapitalGuaranteed(withDefault(applyDefaults, req.getIsCapitalGuaranteed(), BoolStrEnum.TRUE.getCode()));
        p.setTermValue(req.getTermValue());
        p.setTermUnit(req.getTermUnit());
        p.setMinAmount(str(req.getMinAmount()));
        p.setMaxAmount(req.getMaxAmount());
        p.setIncrementAmount(withDefault(applyDefaults, req.getIncrementAmount(), "0"));

        // ============ v2.6 新建产品页字段（产品字段.md） ============
        p.setProductSubType(str(filtered.get("productSubType")));
        p.setSalesChannels(str(filtered.get("salesChannels")));
        p.setForIndividual(withDefault(applyDefaults, str(filtered.get("forIndividual")), BoolStrEnum.TRUE.getCode()));
        p.setForInstitution(withDefault(applyDefaults, str(filtered.get("forInstitution")), BoolStrEnum.FALSE.getCode()));
        // 日期字段已在 ProductTypeFieldValidator 归一化为 yyyyMMdd，直接取 req 防止 filtered 中的旧值覆盖
        p.setRaiseStartDate(str(req.getRaiseStartDate()));
        p.setRaiseEndDate(str(req.getRaiseEndDate()));
        p.setValueDate(str(req.getValueDate()));
        p.setMaturityDate(str(req.getMaturityDate()));
        p.setIsOpenEnded(str(filtered.get("isOpenEnded")));
        p.setOpenFrequency(str(filtered.get("openFrequency")));
        p.setIndividualSingleLimit(str(filtered.get("individualSingleLimit")));
        p.setInstitutionSingleLimit(str(filtered.get("institutionSingleLimit")));
        p.setDailyLimit(str(filtered.get("dailyLimit")));
        p.setSingleCustomerLimit(str(filtered.get("singleCustomerLimit")));
        p.setRateType(str(filtered.get("rateType")));
        p.setAnnualRate(str(filtered.get("annualRate")));
        p.setBenchmarkRate(str(filtered.get("benchmarkRate")));
        p.setFloatMethod(str(filtered.get("floatMethod")));
        p.setFloatValue(str(filtered.get("floatValue")));
        p.setInterestMethod(str(filtered.get("interestMethod")));
        p.setPaymentMethod(str(filtered.get("paymentMethod")));
        p.setDayCountBasis(str(filtered.get("dayCountBasis")));
        p.setEarlyWithdraw(str(filtered.get("earlyWithdraw")));
        p.setEarlyWithdrawInterestMethod(str(filtered.get("earlyWithdrawInterestMethod")));
        p.setAgreedEarlyRate(str(filtered.get("agreedEarlyRate")));
        p.setCanPledge(str(filtered.get("canPledge")));
        p.setCanTransfer(str(filtered.get("canTransfer")));
        p.setAutoRenew(str(filtered.get("autoRenew")));
        p.setAutoRenewTimes(str(filtered.get("autoRenewTimes")));
        p.setIssueTarget(str(filtered.get("issueTarget")));
        p.setCertificateForm(str(filtered.get("certificateForm")));
        p.setIndividualStartAmount(str(filtered.get("individualStartAmount")));
        p.setInstitutionStartAmount(str(filtered.get("institutionStartAmount")));
        p.setTransferPlatform(str(filtered.get("transferPlatform")));
        p.setLinkedTargetType(str(filtered.get("linkedTargetType")));
        p.setTargetDetail(str(filtered.get("targetDetail")));
        p.setReturnType(str(filtered.get("returnType")));
        p.setMinExpectedRate(str(filtered.get("minExpectedRate")));
        p.setMaxExpectedRate(str(filtered.get("maxExpectedRate")));
        p.setHasKnockOut(str(filtered.get("hasKnockOut")));
        p.setKnockOutPrice(str(filtered.get("knockOutPrice")));
        p.setRateFloatRatio(str(filtered.get("rateFloatRatio")));
        p.setTieredInterest(str(filtered.get("tieredInterest")));
        p.setInterestCycle(str(filtered.get("interestCycle")));
        p.setAccountType(str(filtered.get("accountType")));
        p.setAllowOverdraft(str(filtered.get("allowOverdraft")));
        p.setOverdraftLimit(str(filtered.get("overdraftLimit")));
        p.setMinRetainAmount(str(filtered.get("minRetainAmount")));
        p.setNoticePeriod(str(filtered.get("noticePeriod")));
        p.setMinWithdrawAmount(str(filtered.get("minWithdrawAmount")));
        p.setNoticeChannels(str(filtered.get("noticeChannels")));
        p.setAutoTransferNotice(str(filtered.get("autoTransferNotice")));
        p.setAgreementNo(str(filtered.get("agreementNo")));
        p.setAgreementType(str(filtered.get("agreementType")));
        p.setAgreementSignDate(str(filtered.get("agreementSignDate")));
        p.setCounterpartyName(str(filtered.get("counterpartyName")));
        p.setSettlementMethod(str(filtered.get("settlementMethod")));
        p.setEarlyWithdrawClause(str(filtered.get("earlyWithdrawClause")));

        // ============ v1.0.2 营销 / 流程字段 ============
        p.setSummary(str(filtered.get("summary")));
        p.setDetailText(str(filtered.get("detailText")));
        p.setHeroImageUrl(str(filtered.get("heroImageUrl")));
        p.setIsHot(withDefault(applyDefaults, str(filtered.get("isHot")), BoolStrEnum.FALSE.getCode()));
        p.setIsRecommended(withDefault(applyDefaults, str(filtered.get("isRecommended")), BoolStrEnum.FALSE.getCode()));
        p.setApprovalFlowCode(str(filtered.get("approvalFlowCode")));
    }

    /* ==================== 3.1.5 更新（§11.2 完整落地） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.PRODUCT_DETAIL, key = "#id")
    public void updateProduct(Long id, ProductUpdateRequest req, Long operatorId) {
        AurumProduct p = this.getById(id);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        // ① 数据权限
        dataPermissionInterceptor.checkProductAccess(id, p.getOwnerOrgCode());

        // ② 字段白名单过滤（P0-1：静默丢弃）
        Set<String> whitelist = productFeatureConfig.getFieldWhitelist(p.getProductType());
        Map<String, Object> filtered = whitelistFilter.apply(req, whitelist);

        // ③ v2.1 三维状态校验：审批中禁止修改；终止态不可编辑
        productStateService.assertActionAllowed(p, ActionTypeEnum.EDIT);

        // ④ 乐观锁前置（P0-4：前端拿到旧 version → 提示刷新）
        if (req.getVersion() != null && !req.getVersion().equals(p.getVersion())) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED);
        }

        // ⑤ 应用变更（仅从 filtered 读字段）
        if (filtered.containsKey("productName")) p.setProductName(str(filtered.get("productName")));
        if (filtered.containsKey("productShortName")) p.setProductShortName(str(filtered.get("productShortName")));
        if (filtered.containsKey("productNameEn")) p.setProductNameEn(str(filtered.get("productNameEn")));
        if (filtered.containsKey("productStatus")) p.setProductStatus(str(filtered.get("productStatus")));
        if (filtered.containsKey("riskLevel")) p.setRiskLevel(str(filtered.get("riskLevel")));
        if (filtered.containsKey("termValue")) p.setTermValue(str(filtered.get("termValue")));
        if (filtered.containsKey("termUnit")) p.setTermUnit(str(filtered.get("termUnit")));
        if (filtered.containsKey("minAmount")) p.setMinAmount(parseMinAmount(str(filtered.get("minAmount"))));
        if (filtered.containsKey("maxAmount")) p.setMaxAmount(str(filtered.get("maxAmount")));
        if (filtered.containsKey("incrementAmount")) p.setIncrementAmount(str(filtered.get("incrementAmount")));
        if (filtered.containsKey("salesRegion")) p.setSalesRegion(str(filtered.get("salesRegion")));
        if (filtered.containsKey("customerSegment")) p.setCustomerSegment(str(filtered.get("customerSegment")));
        if (filtered.containsKey("summary")) p.setSummary(str(filtered.get("summary")));
        if (filtered.containsKey("detailText")) p.setDetailText(str(filtered.get("detailText")));
        if (filtered.containsKey("heroImageUrl")) p.setHeroImageUrl(str(filtered.get("heroImageUrl")));
        if (filtered.containsKey("isHot")) p.setIsHot(str(filtered.get("isHot")));
        if (filtered.containsKey("isRecommended")) p.setIsRecommended(str(filtered.get("isRecommended")));
        if (filtered.containsKey("approvalFlowCode")) p.setApprovalFlowCode(str(filtered.get("approvalFlowCode")));
        if (StringUtils.hasText(req.getProductCatalogId())) {
            productCatalogService.requireLeafEnabled(req.getProductCatalogId());
            p.setProductCatalogId(req.getProductCatalogId());
        }

        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());

        // ⑥ 乐观锁 CAS（updateById 返回 0 = 并发冲突）
        int rows = this.baseMapper.updateById(p);
        if (rows == 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED);
        }

        // ⑦ 审计追加
        auditLogService.appendUpdate(ProductConstants.BIZ_TYPE_PRODUCT, String.valueOf(id),
            String.valueOf(operatorId), ProductDateRangeUtils.nowStr(),
            "更新产品：" + p.getProductCode());

        // ⑧ 清缓存
        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(id));
        cacheService.evict(CacheNames.FEATURE_SET, id + ":ALL");
    }

    /* ==================== 3.1.4b 保存草稿（仅 DRAFT 状态可续编） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.PRODUCT_DETAIL, key = "#id")
    public void saveDraft(Long id, ProductCreateRequest req, Long operatorId, boolean draft) {
        AurumProduct p = this.getById(id);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        // ① 数据权限 + 仅草稿允许编辑
        dataPermissionInterceptor.checkProductAccess(id, p.getOwnerOrgCode());
        if (!ProductStatusEnum.DRAFT.getCode().equals(p.getProductStatus())) {
            throw new BizException(ErrorCodeEnum.PRODUCT_STATUS_NOT_EDITABLE);
        }

        // ② 白名单（请求类型优先，缺省沿用库内类型）
        String productType = StringUtils.hasText(req.getProductType())
                ? req.getProductType() : p.getProductType();
        Set<String> whitelist = productFeatureConfig.getFieldWhitelist(productType);
        Map<String, Object> filtered = whitelistFilter.apply(req, whitelist);

        // ③ 校验：草稿仅校验已填字段格式；正式提交走全量校验
        if (draft) {
            ProductTypeFieldValidator.validateDraft(req);
        } else {
            ProductTypeFieldValidator.validate(req);
        }

        // ④ 应用字段
        //  · 产品编码/状态不变：草稿编码在首次创建时已落库，续编不再触碰预占
        //  · applyDefaults=false：未填字段保持库内原值（草稿只保存已填信息）
        String originalCode = p.getProductCode();
        if (StringUtils.hasText(req.getProductCatalogId())) {
            AurumProductCatalog catalog = productCatalogService.requireLeafEnabled(req.getProductCatalogId());
            p.setProductCatalogId(req.getProductCatalogId());
            p.setProductTypeSnapshot(catalog.getProductTypeMapping());
        }
        applyFormFields(p, req, filtered, false);
        p.setProductCode(originalCode);
        p.setProductType(productType);
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());

        int rows = this.baseMapper.updateById(p);
        if (rows == 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED);
        }

        // ⑤ 审计 + 清缓存
        auditLogService.appendUpdate(ProductConstants.BIZ_TYPE_PRODUCT, String.valueOf(id),
            String.valueOf(operatorId), ProductDateRangeUtils.nowStr(),
            (draft ? "保存草稿：" : "提交保存：") + originalCode);
        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(id));
        cacheService.evict(CacheNames.FEATURE_SET, id + ":ALL");
    }

    /* ==================== 3.1.3 完整聚合（§7.4 扩 9 段） ==================== */

    @Override
    public ProductFullDetailVO getFullDetail(Long id) {
        AurumProduct p = this.getById(id);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        // 数据权限
        dataPermissionInterceptor.checkProductAccess(id, p.getOwnerOrgCode());

        String pid = String.valueOf(id);
        ProductFullDetailVO vo = new ProductFullDetailVO();

        // 读取 4 特性集（可能部分为 null）
        AurumProductFeatureBiz biz = bizFeatureMapper.selectOne(
            new LambdaQueryWrapper<AurumProductFeatureBiz>()
                .eq(AurumProductFeatureBiz::getProductId, pid));
        AurumProductFeatureIssuer issuer = issuerFeatureMapper.selectOne(
            new LambdaQueryWrapper<AurumProductFeatureIssuer>()
                .eq(AurumProductFeatureIssuer::getProductId, pid));
        AurumProductFeatureCompliance compliance = complianceFeatureMapper.selectOne(
            new LambdaQueryWrapper<AurumProductFeatureCompliance>()
                .eq(AurumProductFeatureCompliance::getProductId, pid));
        AurumProductFeatureDeposit deposit = depositFeatureMapper.selectOne(
            new LambdaQueryWrapper<AurumProductFeatureDeposit>()
                .eq(AurumProductFeatureDeposit::getProductId, pid));

        // ① basic（v2.0.0 从 4 特性集读取执行利率 / 发行机构名）
        ProductBasicVO basic = new ProductBasicVO();
        basic.setId(p.getId());
        basic.setProductCode(p.getProductCode());
        basic.setProductName(p.getProductName());
        basic.setProductStatus(p.getProductStatus());
        basic.setProductType(p.getProductType());
        basic.setProductCategory(p.getProductCategory());
        basic.setRiskLevel(p.getRiskLevel());
        basic.setProductCatalogId(p.getProductCatalogId());
        basic.setProductCatalogName(productCatalogService.fullPathName(p.getProductCatalogId()));
        basic.setLifecycleStage(p.getLifecycleStage());
        basic.setApprovalStatus(p.getApprovalStatus());
        basic.setChannelStatus(p.getChannelStatus());
        basic.setBlockingNode(p.getBlockingNode());
        basic.setLastOperatedAt(p.getLastOperatedAt());
        basic.setRate(deposit == null ? null : deposit.getExecRate());   // execRate 来自 feature_deposit
        basic.setTermValue(p.getTermValue());
        basic.setTermUnit(p.getTermUnit());
        basic.setMinAmount(p.getMinAmount());
        basic.setMaxAmount(p.getMaxAmount());
        basic.setCurrencyCode(p.getCurrencyCode());
        basic.setSummary(p.getSummary());
        basic.setDetailText(p.getDetailText());
        basic.setHeroImageUrl(p.getHeroImageUrl());
        basic.setIsHot(p.getIsHot());
        basic.setIsRecommended(p.getIsRecommended());
        basic.setApprovalFlowCode(p.getApprovalFlowCode());
        basic.setOwnerOrgCode(p.getOwnerOrgCode());
        basic.setOwnerDeptCode(p.getOwnerDeptCode());
        basic.setCreatedAt(p.getCreatedAt());
        basic.setUpdatedAt(p.getUpdatedAt());
        vo.setBasic(basic);

        // ② biz / ③ issuer / ④ compliance / ⑤ deposit
        vo.setBiz(biz);
        vo.setIssuer(issuer);
        vo.setCompliance(compliance);
        vo.setDeposit(deposit);

        // ⑥ params
        List<AurumProductParam> params = paramMapper.selectList(
            new LambdaQueryWrapper<AurumProductParam>()
                .eq(AurumProductParam::getProductId, pid)
                .orderByAsc(AurumProductParam::getSortOrder));
        ProductParamVO paramVO = new ProductParamVO();
        paramVO.setProductId(id);
        paramVO.setInherited(params.stream()
            .filter(x -> "INHERITED".equals(x.getParamScope())).collect(Collectors.toList()));
        paramVO.setCustom(params.stream()
            .filter(x -> "CUSTOM".equals(x.getParamScope())).collect(Collectors.toList()));
        vo.setParams(paramVO);

        // ⑦ pricing（平铺）
        ProductFullDetailVO.PricingVO pricing = new ProductFullDetailVO.PricingVO();
        List<AurumProductRateConfig> configs = rateConfigMapper.selectList(
            new LambdaQueryWrapper<AurumProductRateConfig>()
                .eq(AurumProductRateConfig::getProductId, pid));
        pricing.setRateConfig(configs.isEmpty() ? null : configs.get(0));
        pricing.setTiers(rateTierMapper.selectList(
            new LambdaQueryWrapper<AurumProductRateTier>()
                .eq(AurumProductRateTier::getProductId, pid)
                .orderByAsc(AurumProductRateTier::getSortOrder)));
        pricing.setStrategies(rateStrategyMapper.selectList(
            new LambdaQueryWrapper<AurumProductRateStrategy>()
                .eq(AurumProductRateStrategy::getProductId, pid)));
        pricing.setFeeItems(feeItemMapper.selectList(
            new LambdaQueryWrapper<AurumProductFeeItem>()
                .eq(AurumProductFeeItem::getProductId, pid)));
        pricing.setFeeWaivers(feeWaiverMapper.selectList(
            new LambdaQueryWrapper<AurumProductFeeWaiver>()
                .eq(AurumProductFeeWaiver::getProductId, pid)));
        List<AurumProductFeeCap> caps = feeCapMapper.selectList(
            new LambdaQueryWrapper<AurumProductFeeCap>()
                .eq(AurumProductFeeCap::getProductId, pid));
        pricing.setFeeCap(caps.isEmpty() ? null : caps.get(0));
        vo.setPricing(pricing);

        // ⑧ issueAndShelf
        ProductFullDetailVO.IssueAndShelfVO is = new ProductFullDetailVO.IssueAndShelfVO();
        is.setIssues(issueMapper.selectList(
            new LambdaQueryWrapper<AurumProductIssue>()
                .eq(AurumProductIssue::getProductId, pid)
                .orderByDesc(AurumProductIssue::getCreatedAt)));
        is.setShelfLogs(shelfLogMapper.selectList(
            new LambdaQueryWrapper<AurumProductShelfLog>()
                .eq(AurumProductShelfLog::getProductId, pid)
                .orderByDesc(AurumProductShelfLog::getExecutedAt)));
        vo.setIssueAndShelf(is);

        // ⑨ lifecycle + versions
        vo.setLifecycle(lifecycleMapper.selectList(
            new LambdaQueryWrapper<AurumProductLifecycle>()
                .eq(AurumProductLifecycle::getProductId, pid)
                .orderByAsc(AurumProductLifecycle::getSortOrder)
                .orderByDesc(AurumProductLifecycle::getCreatedAt)));
        vo.setVersions(versionMapper.selectList(
            new LambdaQueryWrapper<AurumProductVersion>()
                .eq(AurumProductVersion::getProductId, pid)
                .orderByDesc(AurumProductVersion::getCreatedAt)));

        return vo;
    }

    /* ==================== 私有辅助方法 ==================== */

    /**
     * 解析并校验起购金额（String → 2 位小数 String）；非法 / <= 0 抛 P01005
     */
    private String parseMinAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCodeEnum.PRODUCT_MIN_AMOUNT_INVALID);
        }
        BigDecimal d;
        try {
            d = new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.PRODUCT_MIN_AMOUNT_INVALID);
        }
        if (d.signum() <= 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_MIN_AMOUNT_INVALID);
        }
        return d.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * null 安全转 String
     */
    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    /**
     * 空串兜底默认值
     */
    private String defaultIfBlank(String v, String d) {
        return StringUtils.hasText(v) ? v : d;
    }

    /**
     * 按场景补默认值：新建时兜底；保存草稿时不补（未填 → null → MyBatis-Plus 不更新该列）
     */
    private String withDefault(boolean applyDefaults, String v, String d) {
        return applyDefaults ? defaultIfBlank(v, d) : v;
    }

    /**
     * 产品创建成功后释放编码预占。
     *
     * <p>事务提交后才真正删除 Redis 预占：提交前失败会回滚，预占仍保留可重试。</p>
     */
    private void releaseCodeAfterCommit(String productCode) {
        if (!StringUtils.hasText(productCode)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    productCodeService.release(productCode);
                }
            });
            return;
        }
        productCodeService.release(productCode);
    }

    /**
     * 三维状态动作；历史数据（三维为空）回退旧状态机
     */
    private List<String> actionsOf(AurumProduct p, UserContext uc) {
        if (StringUtils.hasText(p.getLifecycleStage()) && StringUtils.hasText(p.getApprovalStatus())) {
            return ProductThreeStateMachine.allowedActions(
                p.getLifecycleStage(), p.getApprovalStatus(), p.getChannelStatus());
        }
        return ProductStatusMachine.getActions(p.getProductStatus(), uc);
    }

    /* ==================== 3.1.6 删除（§11.7 级联软删 6 表） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.PRODUCT_DETAIL, key = "#id")
    public void deleteProduct(Long id, Long operatorId) {
        // ① 主表存在性
        AurumProduct p = this.getById(id);
        if (p == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }

        // ② 数据权限
        dataPermissionInterceptor.checkProductAccess(id, p.getOwnerOrgCode());

        // ③ v2.1 状态校验：审批中禁止删除；仅研发准备/发行准备可删
        if (StringUtils.hasText(p.getLifecycleStage())) {
            productStateService.assertActionAllowed(p, ActionTypeEnum.DELETE);
        } else if (!ProductStatusMachine.canDelete(p.getProductStatus())) {
            throw new BizException(ErrorCodeEnum.PRODUCT_DELETE_STATUS_INVALID);
        }

        // ④ 事务内级联软删（顺序：特性集 → 主表 → 版本表；都走 @TableLogic）
        String pid = String.valueOf(id);
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        bizFeatureMapper.softDeleteByProductId(pid, opId, now);
        issuerFeatureMapper.softDeleteByProductId(pid, opId, now);
        complianceFeatureMapper.softDeleteByProductId(pid, opId, now);
        depositFeatureMapper.softDeleteByProductId(pid, opId, now);

        this.removeById(id);

        versionMapper.softDeleteByProductId(pid, opId, now);

        // ⑤ 审计追加
        auditLogService.appendDelete(ProductConstants.BIZ_TYPE_PRODUCT, pid,
            opId, now, "删除产品：" + p.getProductCode() + " / " + p.getProductName());

        // ⑥ 清缓存
        cacheService.evict(CacheNames.PRODUCT_DETAIL, pid);
        cacheService.evict(CacheNames.FEATURE_SET, pid + ":ALL");
    }

    /* ==================== 3.1.7 复制（§11.8 copyScope 分支） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long copyProduct(Long sourceId, ProductCopyRequest req, Long operatorId) {
        // ① 源产品存在性
        AurumProduct source = this.getById(sourceId);
        if (source == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_SOURCE_NOT_EXIST);
        }

        // ② 数据权限（能复制的前提是能看源产品）
        dataPermissionInterceptor.checkProductAccess(sourceId, source.getOwnerOrgCode());

        // ③ copyScope 合法性（Service 层双保险）
        String copyScope = req.getCopyScope();
        if (!ProductCopyScopeEnum.ALL.getCode().equals(copyScope)
            && !ProductCopyScopeEnum.BASIC_ONLY.getCode().equals(copyScope)) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        }

        // ④ next-code 预占校验（产品落库成功后才释放）
        productCodeService.assertReserved(req.getProductCode());

        // ⑤ productCode 唯一性兜底
        Long dup = this.baseMapper.selectCount(
            new LambdaQueryWrapper<AurumProduct>()
                .eq(AurumProduct::getProductCode, req.getProductCode()));
        if (dup != null && dup > 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_DUPLICATE);
        }

        // ⑥ 构建新产品主表（复制基础 + 营销字段；新编码/名称覆盖；机构归当前操作人）
        AurumProduct target = cloneProduct(source);
        target.setId(null);
        target.setProductCode(req.getProductCode());
        target.setProductName(req.getProductName());
        target.setProductStatus(ProductStatusEnum.DRAFT.getCode());

        // 流程字段：不复制（新产品走自己的审批流；模板不复制）
        target.setApprovalFlowCode(null);
        target.setTemplateId(null);
        target.setTemplateName(null);

        // 数据权限：新 owner_org_code = 当前用户机构
        String orgCode = userContext.getOrgCode();
        target.setOwnerOrgCode(orgCode == null ? "ORG-HQ" : orgCode);
        target.setOwnerDeptCode(orgCode == null ? "DEPT-PROD" : orgCode);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        target.setCreatedBy(opId);
        target.setCreatedAt(now);
        target.setUpdatedBy(opId);
        target.setUpdatedAt(now);
        target.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        target.setVersion(ProductConstants.INITIAL_VERSION);
        try {
            this.save(target);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            log.error("[copyProduct] 产品编码唯一索引冲突：code={}, sourceId={}, operator={}",
                req.getProductCode(), sourceId, operatorId);
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_DUPLICATE);
        }
        Long newProductId = target.getId();

        // ⑦ 按 copyScope 分支处理
        if (ProductCopyScopeEnum.ALL.getCode().equals(copyScope)) {
            // 4 特性集 INSERT ... SELECT（PRODUCT_BACKEND §11.8）
            bizFeatureMapper.copyFromSource(sourceId, newProductId, operatorId, now);
            issuerFeatureMapper.copyFromSource(sourceId, newProductId, operatorId, now);
            complianceFeatureMapper.copyFromSource(sourceId, newProductId, operatorId, now);
            depositFeatureMapper.copyFromSource(sourceId, newProductId, operatorId, now);

            // 数据类子表也复制（params / rate / fee，v1.0.1 遗留能力保留）
            copyParams(sourceId, newProductId, operatorId);
            copyRateConfig(sourceId, newProductId, operatorId);
            copyFeeConfig(sourceId, newProductId, operatorId);
        }
        // BASIC_ONLY：仅主表，特性集 / 子表都不复制（后续由 P5 特性集补录页补录）

        // ⑧ 审计追加（标注来源）
        auditLogService.appendCreate(ProductConstants.BIZ_TYPE_PRODUCT, String.valueOf(newProductId),
            opId, now,
            "复制产品：源=" + source.getProductCode() + "，新=" + req.getProductCode()
                + "，copyScope=" + copyScope);

        // ⑨ 清缓存
        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(newProductId));
        cacheService.evict(CacheNames.FEATURE_SET, newProductId + ":ALL");

        // ⑩ 复制成功（事务提交后）释放预占
        releaseCodeAfterCommit(req.getProductCode());

        return newProductId;
    }

    /* ==================== v2.0.0 新增：#17 / #18 4 特性集 ==================== */

    @Override
    public FeatureSetsVO getFeatureSets(Long productId) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());
        return featureSetService.getByProduct(productId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateFeatureSets(Long productId, FeatureSetsUpdateReq request, Long operatorId) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());
        featureSetService.updateFeatureSets(productId, request, operatorId);
    }

    /* ==================== v2.0.0 新增：#22 状态机动作（§11.4） ==================== */

    @Override
    public AllowedActionsResp getAllowedActions(Long productId, UserContext uc) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());
        List<String> actions = actionsOf(p, uc);
        return AllowedActionsResp.of(actions);
    }

    /* ==================== v2.0.0 新增：#21 保存前审批检查（§11.5） ==================== */

    @Override
    public CheckApprovalResp checkApproval(Long productId, CheckApprovalReq req) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());

        List<String> reasons = new ArrayList<>();
        boolean required = false;

        // 遍历待变更字段：查字段元数据 → requiresApproval → 决定是否需要审批
        List<String> fields = req.getFields();
        if (fields != null) {
            for (String field : fields) {
                ProductFieldConfig config = SchemaRegistry.fieldByKey(p.getProductType(), field);
                if (config == null) continue;

                // ① 字段级 requiresApproval
                if (Boolean.TRUE.equals(config.getRequiresApproval())) {
                    required = true;
                    reasons.add(field + " 字段变更需审批（字段定义 requiresApproval=true）");
                }

                // ② 利率变更幅度触发（> 20bp；P1-3 阈值暂硬编码，后续改配置）
                if ("execRate".equals(field) || "baseRate".equals(field)) {
                    String newVal = req.getNewValues() == null ? null : req.getNewValues().get(field);
                    if (newVal != null) {
                        // 旧值取 feature_deposit.execRate（v2.0.0 主表无 baseRate）
                        AurumProductFeatureDeposit deposit = depositFeatureMapper.selectOne(
                            new LambdaQueryWrapper<AurumProductFeatureDeposit>()
                                .eq(AurumProductFeatureDeposit::getProductId, String.valueOf(productId)));
                        String oldStr = deposit == null ? null : deposit.getExecRate();
                        if (oldStr != null) {
                            BigDecimal oldRate = new BigDecimal(oldStr);
                            BigDecimal newRate = new BigDecimal(newVal);
                            if (newRate.subtract(oldRate).abs().compareTo(new BigDecimal("0.2")) > 0) {
                                required = true;
                                reasons.add(field + " 变更幅度 > 20bp，需审批");
                            }
                        }
                    }
                }
            }
        }

        // ③ 推荐审批流（required=true 时给默认值）
        String flowCode = required ? p.getApprovalFlowCode() : null;

        return CheckApprovalResp.of(required, flowCode, reasons);
    }

    /* ==================== v2.0.0 新增：#15 Schema / #20 校验规则 ==================== */

    @Override
    public FeatureConfig getFeatureConfig(String productType) {
        return productFeatureConfig.getFeatureConfig(productType);
    }

    @Override
    public List<FieldValidation> getFieldValidations(String productType) {
        return productFeatureConfig.getFieldValidations(productType);
    }

    /* ==================== 3.1.8 保存为模板 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveAsTemplate(Long productId, ProductSaveAsTemplateRequest req, Long operatorId) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());

        Long dup = templateMapper.selectCount(
            new LambdaQueryWrapper<AurumProductTemplate>()
                .eq(AurumProductTemplate::getTemplateCode, req.getTemplateCode()));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.TEMPLATE_CODE_DUPLICATE);

        AurumProductTemplate t = new AurumProductTemplate();
        t.setTemplateCode(req.getTemplateCode());
        t.setTemplateName(req.getTemplateName());
        t.setProductType(p.getProductType());
        t.setDescription(defaultIfBlank(req.getDescription(), p.getSummary()));
        t.setTags(req.getTags());
        t.setTemplateConfig(buildTemplateConfigFromProduct(p));
        t.setUsageCount("0");
        t.setSystemFlag(BoolStrEnum.FALSE.getCode());
        t.setCreatedBy(String.valueOf(operatorId));
        t.setCreatedAt(ProductDateRangeUtils.nowStr());
        t.setUpdatedBy(String.valueOf(operatorId));
        t.setUpdatedAt(ProductDateRangeUtils.nowStr());
        t.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        t.setTemplateVersion(ProductConstants.INITIAL_STRING_VERSION);
        t.setVersion(ProductConstants.INITIAL_VERSION);
        templateMapper.insert(t);
        return t.getId();
    }

    /* ==================== 3.1.9 批量上下架（M13：去外层事务，允许部分成功） ==================== */

    @Override
    public Map<String, Object> batchShelf(List<String> productIds, String actionType,
                                          String channels, String effectiveDate,
                                          boolean needApproval, Long operatorId) {
        int success = 0;
        List<Map<String, Object>> failItems = new ArrayList<>();
        String needApprovalStr = needApproval ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode();

        for (String pidStr : productIds) {
            try {
                ShelfCreateRequest r = new ShelfCreateRequest();
                r.setProductId(Long.valueOf(pidStr));
                r.setActionType(actionType);
                r.setChannels(channels);
                r.setEffectiveDate(effectiveDate);
                r.setNeedApproval(needApprovalStr);
                productShelfService.create(r, operatorId);
                success++;
            } catch (Exception e) {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("productId", pidStr);
                f.put("reason", e.getMessage());
                failItems.add(f);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", String.valueOf(success));
        result.put("failCount", String.valueOf(failItems.size()));
        result.put("failItems", failItems);
        return result;
    }

    /* ==================== 3.1.10 批量删除（M13：去外层事务，允许部分成功） ==================== */

    @Override
    public Map<String, Object> batchDelete(List<String> productIds, Long operatorId) {
        int success = 0;
        List<Map<String, Object>> failItems = new ArrayList<>();
        for (String pid : productIds) {
            try {
                deleteProduct(Long.valueOf(pid), operatorId);
                success++;
            } catch (Exception e) {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("productId", pid);
                f.put("reason", e.getMessage());
                failItems.add(f);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", String.valueOf(success));
        result.put("failCount", String.valueOf(failItems.size()));
        result.put("failItems", failItems);
        return result;
    }

    /* ==================== 3.1.11 导出 ==================== */

    @Override
    public Map<String, String> exportProducts(ProductExportRequest request) {
        long count = this.baseMapper.selectCount(new LambdaQueryWrapper<>());
        if (count > bizProps.getExportMaxRows()) {
            throw new BizException(ErrorCodeEnum.PRODUCT_EXPORT_LIMIT, bizProps.getExportMaxRows());
        }
        String date = LocalDate.now().format(DATE_FMT);
        String format = StringUtils.hasText(request.getFormat()) ? request.getFormat() : "xlsx";
        Map<String, String> r = new LinkedHashMap<>();
        r.put("fileUrl", FilePaths.productExport(date, format));
        r.put("fileName", "产品列表_" + date + "." + format);
        r.put("fileSize", "204800");
        return r;
    }

    /* ==================== 3.1.12 状态计数（M23：SQL 聚合） ==================== */

    @Override
    public ProductStatusCountVO getStatusCount(ProductPageRequest req) {
        ProductStatusCountVO vo = new ProductStatusCountVO();
        Map<String, Long> lifecycle = countGroupBy(req, "lifecycle_stage");
        Map<String, Long> approval = countGroupBy(req, "approval_status");
        Map<String, Long> channel = countGroupBy(req, "channel_status");
        for (LifecycleStageEnum e : LifecycleStageEnum.values()) {
            vo.getLifecycleCount().put(e.getCode(), String.valueOf(lifecycle.getOrDefault(e.getCode(), 0L)));
        }
        for (ApprovalStatusEnum e : ApprovalStatusEnum.values()) {
            if (e == ApprovalStatusEnum.DRAFT) continue;
            vo.getApprovalCount().put(e.getCode(), String.valueOf(approval.getOrDefault(e.getCode(), 0L)));
        }
        for (ChannelStatusEnum e : ChannelStatusEnum.values()) {
            vo.getChannelCount().put(e.getCode(), String.valueOf(channel.getOrDefault(e.getCode(), 0L)));
        }
        return vo;
    }

    /**
     * 三维计数共用过滤条件
     */
    private Map<String, Long> countGroupBy(ProductPageRequest req, String column) {
        QueryWrapper<AurumProduct> qw = new QueryWrapper<>();
        qw.select(column, "COUNT(*) AS cnt")
            .eq("deleted_flag", ProductConstants.LOGIC_NOT_DELETED_STR);
        if (StringUtils.hasText(req.getProductName())) qw.like("product_name", req.getProductName());
        if (StringUtils.hasText(req.getProductStatus())) qw.eq("product_status", req.getProductStatus());
        if (StringUtils.hasText(req.getProductType())) qw.eq("product_type", req.getProductType());
        if (StringUtils.hasText(req.getProductCode())) qw.eq("product_code", req.getProductCode());
        if (StringUtils.hasText(req.getRiskLevel())) qw.eq("risk_level", req.getRiskLevel());
        if (StringUtils.hasText(req.getTermUnit())) qw.eq("term_unit", req.getTermUnit());
        if (StringUtils.hasText(req.getSalesRegion())) qw.eq("sales_region", req.getSalesRegion());
        if (StringUtils.hasText(req.getCustomerSegment())) qw.eq("customer_segment", req.getCustomerSegment());
        if (StringUtils.hasText(req.getMinAmountMin())) qw.ge("min_amount", req.getMinAmountMin());
        if (StringUtils.hasText(req.getMinAmountMax())) qw.le("min_amount", req.getMinAmountMax());
        if (StringUtils.hasText(req.getUpdatedAtStart()))
            qw.ge("updated_at", ProductDateRangeUtils.toDayStart(req.getUpdatedAtStart()));
        if (StringUtils.hasText(req.getUpdatedAtEnd()))
            qw.le("updated_at", ProductDateRangeUtils.toDayEnd(req.getUpdatedAtEnd()));
        Set<String> catalogIds = productCatalogService.selfAndDescendantIds(req.getProductCatalogId());
        if (!catalogIds.isEmpty()) qw.in("product_catalog_id", catalogIds);
        qw.eq(StringUtils.hasText(req.getLifecycleStage()), "lifecycle_stage", req.getLifecycleStage())
            .eq(StringUtils.hasText(req.getApprovalStatus()), "approval_status", req.getApprovalStatus())
            .eq(StringUtils.hasText(req.getChannelStatus()), "channel_status", req.getChannelStatus());
        qw.groupBy(column);
        dataPermissionInterceptor.applyOrgFilter(qw, false);

        Map<String, Long> result = new LinkedHashMap<>();
        for (Map<String, Object> row : this.baseMapper.selectMaps(qw)) {
            Object key = row.get(column);
            Object cntVal = row.get("cnt");
            long cnt = (cntVal instanceof Number) ? ((Number) cntVal).longValue() : 0L;
            result.merge(key == null ? "" : String.valueOf(key), cnt, Long::sum);
        }
        return result;
    }

    /* ==================== 私有工具：复制 / 快照 ==================== */

    /**
     * 复制主表字段（38 字段版）。
     *
     * <p>不复制：</p>
     * <ul>
     *   <li>{@code id}（由外层设置 null）</li>
     *   <li>{@code productCode} / {@code productName}（由外层覆盖）</li>
     *   <li>{@code productStatus}（由外层置 DRAFT）</li>
     *   <li>{@code ownerOrgCode} / {@code ownerDeptCode}（由外层置当前用户机构）</li>
     *   <li>{@code approvalFlowCode} / {@code templateId} / {@code templateName}（由外层置 null）</li>
     *   <li>审计 4 + {@code deletedFlag} + {@code version}（由 MyMetaObjectHandler 填充）</li>
     * </ul>
     */
    private AurumProduct cloneProduct(AurumProduct src) {
        AurumProduct dst = new AurumProduct();
        dst.setProductShortName(src.getProductShortName());
        dst.setProductNameEn(src.getProductNameEn());
        dst.setProductCategory(src.getProductCategory());
        dst.setProductType(src.getProductType());
        dst.setEstablishDate(src.getEstablishDate());
        dst.setValueDate(src.getValueDate());
        dst.setMaturityDate(src.getMaturityDate());
        dst.setTermValue(src.getTermValue());
        dst.setTermUnit(src.getTermUnit());
        dst.setCurrencyCode(src.getCurrencyCode());
        dst.setMinAmount(src.getMinAmount());
        dst.setIncrementAmount(src.getIncrementAmount());
        dst.setMaxAmount(src.getMaxAmount());
        dst.setSalesRegion(src.getSalesRegion());
        dst.setRiskLevel(src.getRiskLevel());
        dst.setIsCapitalGuaranteed(src.getIsCapitalGuaranteed());
        dst.setMinRiskAssessLevel(src.getMinRiskAssessLevel());
        dst.setCustomerSegment(src.getCustomerSegment());
        // v1.0.2 营销字段
        dst.setSummary(src.getSummary());
        dst.setDetailText(src.getDetailText());
        dst.setHeroImageUrl(src.getHeroImageUrl());
        dst.setIsHot(src.getIsHot());
        dst.setIsRecommended(src.getIsRecommended());
        return dst;
    }

    /**
     * 复制产品参数（rate / fee 子表的补充，v1.0.1 遗留能力保留）
     */
    private void copyParams(Long srcId, Long dstId, Long operatorId) {
        List<AurumProductParam> src = paramMapper.selectList(
            new LambdaQueryWrapper<AurumProductParam>()
                .eq(AurumProductParam::getProductId, String.valueOf(srcId)));
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        for (AurumProductParam x : src) {
            AurumProductParam c = new AurumProductParam();
            c.setProductId(String.valueOf(dstId));
            c.setParamScope(x.getParamScope());
            c.setParamGroup(x.getParamGroup());
            c.setParamKey(x.getParamKey());
            c.setParamLabel(x.getParamLabel());
            c.setParamValue(x.getParamValue());
            c.setParamType(x.getParamType());
            c.setSortOrder(x.getSortOrder());
            c.setRequiredFlag(x.getRequiredFlag());
            c.setCreatedBy(opId);
            c.setCreatedAt(now);
            c.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            paramMapper.insert(c);
        }
    }

    /**
     * 复制利率配置（rate_config 单条）
     */
    private void copyRateConfig(Long srcId, Long dstId, Long operatorId) {
        AurumProductRateConfig src = rateConfigMapper.selectOne(
            new LambdaQueryWrapper<AurumProductRateConfig>()
                .eq(AurumProductRateConfig::getProductId, String.valueOf(srcId))
                .last("LIMIT 1"));
        if (src == null) return;

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductRateConfig c = new AurumProductRateConfig();
        c.setProductId(String.valueOf(dstId));
        c.setRateType(src.getRateType());
        c.setBaseRate(src.getBaseRate());
        c.setFloatBase(src.getFloatBase());
        c.setFloatValue(src.getFloatValue());
        c.setInterestCalcMode(src.getInterestCalcMode());
        c.setInterestBaseDays(src.getInterestBaseDays());
        c.setAssetYieldRate(src.getAssetYieldRate());
        c.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        c.setCreatedBy(opId);
        c.setCreatedAt(now);
        c.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        rateConfigMapper.insert(c);
    }

    /**
     * 复制费用配置（fee_item + fee_waiver）
     */
    private void copyFeeConfig(Long srcId, Long dstId, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        List<AurumProductFeeItem> items = feeItemMapper.selectList(
            new LambdaQueryWrapper<AurumProductFeeItem>()
                .eq(AurumProductFeeItem::getProductId, String.valueOf(srcId)));
        for (AurumProductFeeItem x : items) {
            AurumProductFeeItem c = new AurumProductFeeItem();
            c.setProductId(String.valueOf(dstId));
            c.setFeeCategory(x.getFeeCategory());
            c.setFeeCode(x.getFeeCode());
            c.setFeeName(x.getFeeName());
            c.setFeeDesc(x.getFeeDesc());
            c.setFeeMode(x.getFeeMode());
            c.setFeeValue(x.getFeeValue());
            c.setEnabledFlag(x.getEnabledFlag());
            c.setEffectiveDate(x.getEffectiveDate());
            c.setCreatedBy(opId);
            c.setCreatedAt(now);
            c.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            feeItemMapper.insert(c);
        }
        List<AurumProductFeeWaiver> waivers = feeWaiverMapper.selectList(
            new LambdaQueryWrapper<AurumProductFeeWaiver>()
                .eq(AurumProductFeeWaiver::getProductId, String.valueOf(srcId)));
        for (AurumProductFeeWaiver x : waivers) {
            AurumProductFeeWaiver c = new AurumProductFeeWaiver();
            c.setProductId(String.valueOf(dstId));
            c.setWaiverCode(x.getWaiverCode());
            c.setWaiverName(x.getWaiverName());
            c.setWaiverDesc(x.getWaiverDesc());
            c.setApplyScope(x.getApplyScope());
            c.setDiscountRatio(x.getDiscountRatio());
            c.setEnabledFlag(x.getEnabledFlag());
            c.setCreatedBy(opId);
            c.setCreatedAt(now);
            c.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            feeWaiverMapper.insert(c);
        }
    }

    /**
     * 从产品构建模板配置 JSON（供 instantiate 使用）
     */
    private String buildTemplateConfigFromProduct(AurumProduct p) {
        Map<String, Object> cfg = new LinkedHashMap<>();
        cfg.put("productType", p.getProductType());
        cfg.put("productCategory", p.getProductCategory());
        cfg.put("termValue", p.getTermValue());
        cfg.put("termUnit", p.getTermUnit());
        cfg.put("minAmount", p.getMinAmount());
        cfg.put("maxAmount", p.getMaxAmount());
        cfg.put("riskLevel", p.getRiskLevel());
        try {
            return objectMapper.writeValueAsString(cfg);
        } catch (Exception e) {
            return "{}";
        }
    }

    /* ==================== v2.0.0 补充（批次 9 追加） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public com.target.ufs.product.dto.response.change.SubmitResultVO submitProduct(
        Long productId, Long flowId, Long operatorId) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());

        boolean issueStage = LifecycleStageEnum.ISSUE_PREPARING.getCode().equals(p.getLifecycleStage());
        productStateService.assertActionAllowed(p, ActionTypeEnum.SUBMIT);
        if (issueStage) {
            saleFileService.assertComplete(productId);
        }

        Long resolvedFlowId = flowId;
        if (resolvedFlowId == null) {
            var flow = approvalFlowService.findEnabledByBizType(issueStage
                    ? BizTypeEnum.PRODUCT_ISSUE.getCode() : BizTypeEnum.PRODUCT.getCode());
            if (flow == null) throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_NOT_EXIST,
                    issueStage ? "未配置启用的发行准入审批流" : "未配置启用的研发准入审批流");
            resolvedFlowId = flow.getId();
        }

        ApprovalSubmitRequest submitRequest = new ApprovalSubmitRequest();
        submitRequest.setBizType(issueStage
                ? BizTypeEnum.PRODUCT_ISSUE.getCode() : BizTypeEnum.PRODUCT.getCode());
        submitRequest.setBizId(productId);
        submitRequest.setFlowId(resolvedFlowId);

        com.target.ufs.product.dto.response.change.SubmitResultVO result =
                approvalService.submit(submitRequest, operatorId);

        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(productId));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public com.target.ufs.product.dto.response.change.SubmitResultVO submitForApproval(
        Long productId, ProductCreateRequest request, Long flowId, Long operatorId) {
        saveDraft(productId, request, operatorId, false);
        return submitProduct(productId, flowId, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateProduct(Long productId, String activeFlag, Long operatorId) {
        AurumProduct p = this.getById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        dataPermissionInterceptor.checkProductAccess(productId, p.getOwnerOrgCode());

        String flag = Boolean.TRUE.equals(
            "TRUE".equalsIgnoreCase(activeFlag)) ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode();

        AurumProductFeatureCompliance compliance = complianceFeatureMapper.selectOne(
            new LambdaQueryWrapper<AurumProductFeatureCompliance>()
                .eq(AurumProductFeatureCompliance::getProductId, String.valueOf(productId)));
        if (compliance == null) {
            throw new BizException(ErrorCodeEnum.FEATURE_SET_NOT_EXIST);
        }
        compliance.setProductActiveFlag(flag);
        compliance.setUpdatedBy(String.valueOf(operatorId));
        compliance.setUpdatedAt(ProductDateRangeUtils.nowStr());
        complianceFeatureMapper.updateById(compliance);

        auditLogService.appendUpdate(ProductConstants.BIZ_TYPE_PRODUCT, String.valueOf(productId),
            String.valueOf(operatorId), ProductDateRangeUtils.nowStr(),
            "启用/停用：activeFlag=" + flag);

        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(productId));
        cacheService.evict(CacheNames.FEATURE_SET, productId + ":ALL");
    }

    @Override
    public List<Map<String, Object>> batchAllowedActions(
        List<Long> ids, com.target.ufs.product.common.context.UserContext uc) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) return result;
        // 一次性批量查主表
        List<AurumProduct> products = this.baseMapper.selectBatchIds(ids);
        Map<Long, AurumProduct> map = products.stream()
            .collect(Collectors.toMap(AurumProduct::getId, x -> x, (a, b) -> a));
        for (Long id : ids) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", String.valueOf(id));
            AurumProduct p = map.get(id);
            if (p == null) {
                item.put("actions", new ArrayList<>());
            } else {
                item.put("actions", actionsOf(p, uc));
            }
            result.add(item);
        }
        return result;
    }

    @Override
    public com.target.ufs.product.dto.response.product.NextCodeResp nextCode(
        String productType, boolean reserve) {
        return productCodeService.generate(productType, reserve);
    }

    @Override
    public List<Map<String, Object>> exportTemplate(String productType) {
        // 从 SchemaRegistry 导出列定义（fieldCode / fieldLabel / order）
        List<Map<String, Object>> columns = new ArrayList<>();
        productFeatureConfig.getFeatureConfig(productType).getSteps();  // 触发校验（productType 非法时抛异常）
        SchemaRegistry.fieldsByProductType(productType).forEach(f -> {
            Map<String, Object> col = new LinkedHashMap<>();
            col.put("fieldCode", f.getKey());
            col.put("fieldLabel", f.getLabel());
            col.put("order", f.getOrder());
            columns.add(col);
        });
        return columns;
    }

    /**
     * 内部：回查审批实例编码（供 submitProduct 返回 instanceCode）
     */
    private AurumApprovalInstanceRef loadInstanceRef(Long instanceId) {
        var inst = approvalInstanceMapper.selectById(instanceId);
        return inst == null ? null : new AurumApprovalInstanceRef(inst.getInstanceCode());
    }

    /**
     * 内部轻量包装（仅承载 instanceCode）
     */
    private record AurumApprovalInstanceRef(String instanceCode) {
    }
}
