package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.convert.ProductConvert;
import com.target.ydbank.product.dto.ProductChannelVO;
import com.target.ydbank.product.dto.ProductDetailVO;
import com.target.ydbank.product.dto.ProductFieldGroupVO;
import com.target.ydbank.product.dto.ProductFieldVO;
import com.target.ydbank.product.dto.ProductQueryDTO;
import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.dto.ProductVO;
import com.target.ydbank.product.entity.PrdCatalog;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductChannel;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.AttachmentSource;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldStage;
import com.target.ydbank.product.enums.ProductAction;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.ShelfStatus;
import com.target.ydbank.product.mapper.PrdCatalogMapper;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductCodeGenerator;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFieldSupport;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.ProductFileRegistry;
import com.target.ydbank.product.support.UserContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 产品台账与申报实现。
 * <p>
 * 关键约束：产品代码由系统生成、全局唯一且删除不释放（R-023）；创建时快照字段定义版本（R-024）；
 * 写操作携带幂等键（R-035）；状态流转使用条件更新（R-034）；审批拒回落草稿、
 * 无可用模板落待审批（《附录 B.1》《附录 C》R-017）。
 * <p>
 * 审批结果回写：配置中心审批引擎未定义回调契约，产品详情查询时按审批实例状态自愈同步
 * （见 docs/progress.md [待确认]）。
 */
@Service
public class ProductServiceImpl implements ProductService {

    /** 新增草稿幂等业务类型 */
    private static final String BIZ_TYPE_CREATE = "PRODUCT_DRAFT_CREATE";

    /** 保存草稿幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_DRAFT_UPDATE";

    /** 删除草稿幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PRODUCT_DRAFT_DELETE";

    /** 提交申报幂等业务类型 */
    private static final String BIZ_TYPE_SUBMIT = "PRODUCT_DECLARE_SUBMIT";

    /** 台账手动提交幂等业务类型 */
    private static final String BIZ_TYPE_MANUAL_SUBMIT = "PRODUCT_DECLARE_MANUAL_SUBMIT";

    /** 缺省币种 */
    private static final String DEFAULT_CURRENCY = "CNY";

    /** 系统生成产品代码的最大尝试次数：仅当历史手工编码占用了同号时重取 */
    private static final int CODE_ALLOCATE_ATTEMPTS = 5;

    /** 默认紧急程度 */
    private static final String DEFAULT_URGENCY = "NORMAL";

    /** 审批实例状态：待提交（无可用模板） */
    private static final String APPROVAL_PENDING_SUBMIT = "PENDING_SUBMIT";

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final PrdProductChannelMapper prdProductChannelMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final PrdFieldDefMapper prdFieldDefMapper;

    private final PrdCatalogMapper prdCatalogMapper;

    private final ProductConvert productConvert;

    private final ProductApprovalGateway productApprovalGateway;

    private final ProductApprovalSynchronizer productApprovalSynchronizer;

    private final ProductCodeGenerator productCodeGenerator;

    private final ProductFileGateway productFileGateway;

    private final ProductFileRegistry productFileRegistry;

    private final StringRedisTemplate redisTemplate;

    public ProductServiceImpl(PrdProductMapper prdProductMapper, PrdProductExtMapper prdProductExtMapper,
                              PrdProductChannelMapper prdProductChannelMapper, PrdTypeMapper prdTypeMapper,
                              PrdFieldDefMapper prdFieldDefMapper, PrdCatalogMapper prdCatalogMapper,
                              ProductConvert productConvert, ProductApprovalGateway productApprovalGateway,
                              ProductApprovalSynchronizer productApprovalSynchronizer,
                              ProductCodeGenerator productCodeGenerator,
                              ProductFileGateway productFileGateway, ProductFileRegistry productFileRegistry,
                              StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.prdProductChannelMapper = prdProductChannelMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.prdFieldDefMapper = prdFieldDefMapper;
        this.prdCatalogMapper = prdCatalogMapper;
        this.productConvert = productConvert;
        this.productApprovalGateway = productApprovalGateway;
        this.productApprovalSynchronizer = productApprovalSynchronizer;
        this.productCodeGenerator = productCodeGenerator;
        this.productFileGateway = productFileGateway;
        this.productFileRegistry = productFileRegistry;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDraft(ProductSaveDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_CREATE, idempotentKey, () -> doCreateDraft(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(Long productId, ProductSaveDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            doUpdateDraft(productId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraft(Long productId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            doDeleteDraft(productId);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductSubmitResultVO submit(Long productId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_SUBMIT, idempotentKey, () -> doSubmit(productId, idempotentKey));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductSubmitResultVO manualSubmit(Long productId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_MANUAL_SUBMIT, idempotentKey,
                () -> doManualSubmit(productId, idempotentKey));
    }

    @Override
    public Page<ProductVO> page(ProductQueryDTO query) {
        Long userId = requireUser();
        Page<PrdProduct> page = prdProductMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), buildQuery(query, userId));
        Page<ProductVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toVOList(page.getRecords()));
        return result;
    }

    @Override
    public List<ProductVO> export(ProductQueryDTO query) {
        Long userId = requireUser();
        return toVOList(prdProductMapper.selectList(buildQuery(query, userId)));
    }

    @Override
    public ProductDetailVO detail(Long productId) {
        PrdProduct product = requireProduct(productId);
        ApprovalInstanceDTO instance = productApprovalSynchronizer.sync(product);
        boolean templateAvailable = ProductStatus.PENDING_APPROVAL.name().equals(product.getProdStatus())
                && isTemplateAvailable();
        ProductVO vo = buildVO(product, loadTypeNames(List.of(product))
                .get(product.getProdTypeId()), loadCatalogNames(List.of(product))
                .get(product.getCatalogId()), templateAvailable);
        if (instance != null) {
            vo.setApprovalInstanceId(instance.getId());
            vo.setApprovalInstanceNo(instance.getInstanceNo());
            vo.setApprovalStatus(instance.getStatus());
        }
        ProductDetailVO detail = new ProductDetailVO();
        detail.setProduct(vo);
        detail.setGroups(buildGroups(product));
        detail.setChannels(listChannels(productId));
        return detail;
    }

    /**
     * 新增草稿：系统生成产品代码，校验产品类型可用并固化字段定义版本快照（R-023、R-024）。
     */
    private Long doCreateDraft(ProductSaveDTO dto) {
        Long userId = requireUser();
        PrdType type = requireEnabledType(dto.getProdTypeId());
        List<PrdFieldDef> defs = prdFieldDefMapper.selectByTypeAndVersion(type.getId(), type.getFieldVersion());
        Map<String, PrdFieldDef> defIndex = ProductFieldSupport.indexByCode(defs);
        Map<String, String> values = ProductFieldSupport.toValueMap(dto.getFields());
        ProductFieldSupport.assertInSnapshot(defIndex, values);
        ProductFieldSupport.validateValues(defIndex, values);

        PrdProduct product = productConvert.toEntity(dto);
        product.setId(IdWorker.getId());
        product.setProdCode(allocateProdCode(type.getProdTypeCode()));
        product.setProdTypeId(type.getId());
        product.setProdTypeCode(type.getProdTypeCode());
        product.setFieldVersion(type.getFieldVersion());
        product.setProdStatus(ProductStatus.DRAFT.name());
        product.setShelfStatus(ShelfStatus.OFF_SHELF.name());
        product.setIssueCompleteFlag(0);
        product.setOwnerUserId(userId);
        if (!StringUtils.hasText(product.getCurrency())) {
            product.setCurrency(DEFAULT_CURRENCY);
        }
        ProductFieldSupport.applyBaseValues(product, values);
        try {
            prdProductMapper.insert(product);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.PRODUCT_CODE_DUPLICATED);
        }
        saveExtValues(product.getId(), defIndex, values);
        return product.getId();
    }

    /**
     * 系统生成产品代码：取号由 {@link ProductCodeGenerator} 提交，遇到历史编码占用同号时重取（R-023）。
     */
    private String allocateProdCode(String prodTypeCode) {
        for (int attempt = 0; attempt < CODE_ALLOCATE_ATTEMPTS; attempt++) {
            String prodCode = productCodeGenerator.next(prodTypeCode);
            if (prdProductMapper.countByProdCode(prodCode) == 0) {
                return prodCode;
            }
        }
        throw new BizException(ErrorCode.PRODUCT_CODE_DUPLICATED, "产品代码生成冲突，请重试");
    }

    /**
     * 保存草稿：仅草稿状态可修改；产品代码由系统生成后不再变更（R-023）。
     */
    private void doUpdateDraft(Long productId, ProductSaveDTO dto) {
        PrdProduct existing = requireProduct(productId);
        if (Integer.valueOf(1).equals(existing.getIssueCompleteFlag())) {
            // R-027：发行信息完整后申报基础信息锁定，后续修改须走产品变更流程
            throw new BizException(ErrorCode.PRODUCT_ISSUE_LOCKED);
        }
        if (!ProductStatus.DRAFT.name().equals(existing.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_NOT_EDITABLE);
        }
        List<PrdFieldDef> defs = prdFieldDefMapper.selectByTypeAndVersion(existing.getProdTypeId(),
                existing.getFieldVersion());
        Map<String, PrdFieldDef> defIndex = ProductFieldSupport.indexByCode(defs);
        Map<String, String> values = ProductFieldSupport.toValueMap(dto.getFields());
        ProductFieldSupport.assertInSnapshot(defIndex, values);
        ProductFieldSupport.validateValues(defIndex, values);

        Integer originalVersion = existing.getVersion();
        productConvert.updateEntity(dto, existing);
        if (existing.getVersion() == null) {
            // 请求未传版本号时沿用已读取的乐观锁版本
            existing.setVersion(originalVersion);
        }
        ProductFieldSupport.applyBaseValues(existing, values);
        if (prdProductMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        saveExtValues(productId, defIndex, values);
    }

    /**
     * 删除草稿：逻辑删除产品与扩展要素，产品代码不释放（R-023）。
     */
    private void doDeleteDraft(Long productId) {
        PrdProduct existing = requireProduct(productId);
        if (!ProductStatus.DRAFT.name().equals(existing.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        Long userId = requireUser();
        prdProductExtMapper.logicDeleteByProduct(productId, userId);
        prdProductMapper.deleteById(productId);
    }

    /**
     * 提交申报：必填校验 → 生成审批单文件 → 状态条件更新 → 启动审批流。
     * <p>
     * 无可用审批模板时审批实例置待提交，产品落待审批，可在台账手动提交（R-017、附录 B.1）。
     */
    private ProductSubmitResultVO doSubmit(Long productId, String idempotentKey) {
        Long userId = requireUser();
        PrdProduct product = requireProduct(productId);
        if (!ProductStatus.DRAFT.name().equals(product.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        List<PrdFieldDef> declareDefs = loadDeclareDefs(product);
        Map<String, String> values = effectiveValues(product);
        ProductFieldSupport.assertRequired(declareDefs, values);

        Long fileId = productFileGateway.generateDeclareFile(buildApprovalFileName(product),
                buildApprovalSheet(product, declareDefs, values), product.getId(), product.getProdCode());
        productFileRegistry.register(productId, ProductConstants.FILE_CODE_DECLARE_APPROVAL + productId,
                buildApprovalFileName(product), ProductFileType.APPROVAL, null,
                AttachmentSource.GENERATED.name(), fileId);
        if (prdProductMapper.casUpdateStatus(productId, ProductStatus.DRAFT.name(),
                ProductStatus.DECLARE_PENDING.name(), LocalDateTime.now(), userId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        ApprovalInstanceDTO instance = productApprovalGateway.submit(buildSubmitCommand(product, userId),
                idempotentKey);
        // 提交审批即形成引用，此后文件不可删除（R-032）
        productFileRegistry.markReferenced(productId);
        String prodStatus = ProductStatus.DECLARE_PENDING.name();
        if (instance != null && APPROVAL_PENDING_SUBMIT.equals(instance.getStatus())) {
            if (prdProductMapper.casUpdateStatus(productId, ProductStatus.DECLARE_PENDING.name(),
                    ProductStatus.PENDING_APPROVAL.name(), null, userId) > 0) {
                prodStatus = ProductStatus.PENDING_APPROVAL.name();
            }
        }
        return buildResult(productId, prodStatus, instance, fileId);
    }

    /**
     * 台账手动提交：仅待审批状态且存在可用模板时执行，按审批实例所属流程回到对应待审状态（附录 B.1）。
     */
    private ProductSubmitResultVO doManualSubmit(Long productId, String idempotentKey) {
        Long userId = requireUser();
        PrdProduct product = requireProduct(productId);
        if (!ProductStatus.PENDING_APPROVAL.name().equals(product.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        if (!productApprovalGateway.hasEnabledFlow()) {
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_TEMPLATE_UNAVAILABLE);
        }
        ApprovalInstanceDTO instance = productApprovalGateway.getInstance(productId,
                ProductConstants.BIZ_TYPE_DECLARE);
        String targetStatus = ProductStatus.DECLARE_PENDING.name();
        if (instance == null || instance.getId() == null) {
            instance = productApprovalGateway.getInstance(productId, ProductConstants.BIZ_TYPE_ISSUE);
            targetStatus = ProductStatus.ISSUE_PENDING.name();
        }
        if (instance == null || instance.getId() == null) {
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_INSTANCE_NOT_FOUND);
        }
        productApprovalGateway.manualSubmit(instance.getId(), idempotentKey);
        if (prdProductMapper.casUpdateStatus(productId, ProductStatus.PENDING_APPROVAL.name(),
                targetStatus, null, userId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        return buildResult(productId, targetStatus, instance, null);
    }

    /**
     * 字段值落库：逐字段更新，缺失则按字段定义快照新增行。
     */
    private void saveExtValues(Long productId, Map<String, PrdFieldDef> defIndex, Map<String, String> values) {
        Long operatorId = UserContextHolder.get();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (prdProductExtMapper.updateValue(productId, entry.getKey(), entry.getValue(), operatorId) > 0) {
                continue;
            }
            PrdFieldDef def = defIndex.get(entry.getKey());
            if (def == null) {
                continue;
            }
            PrdProductExt ext = new PrdProductExt();
            ext.setId(IdWorker.getId());
            ext.setProductId(productId);
            ext.setFieldCode(entry.getKey());
            ext.setFieldValue(entry.getValue());
            ext.setStage(def.getStage());
            ext.setFieldVersion(def.getDefVersion());
            ext.setGroupName(def.getGroupName());
            ext.setSortNo(def.getSortNo() == null ? 0 : def.getSortNo());
            try {
                prdProductExtMapper.insert(ext);
            } catch (DuplicateKeyException ex) {
                // 唯一索引兜底并发新增同一字段
                prdProductExtMapper.updateValue(productId, entry.getKey(), entry.getValue(), operatorId);
            }
        }
    }

    /**
     * 台账查询条件：数据范围按归属用户过滤，超级管理员可查看全部（R-037、R-038）。
     */
    private LambdaQueryWrapper<PrdProduct> buildQuery(ProductQueryDTO query, Long userId) {
        LambdaQueryWrapper<PrdProduct> wrapper = Wrappers.<PrdProduct>lambdaQuery()
                .like(StringUtils.hasText(query.getProdName()), PrdProduct::getProdName, query.getProdName())
                .like(StringUtils.hasText(query.getProdCode()), PrdProduct::getProdCode, query.getProdCode())
                .eq(query.getProdTypeId() != null, PrdProduct::getProdTypeId, query.getProdTypeId())
                .eq(StringUtils.hasText(query.getProdStatus()), PrdProduct::getProdStatus, query.getProdStatus())
                .eq(query.getCatalogId() != null, PrdProduct::getCatalogId, query.getCatalogId())
                .eq(query.getCreateBy() != null, PrdProduct::getCreateBy, query.getCreateBy())
                .ge(query.getCreateDateFrom() != null, PrdProduct::getCreateTime,
                        query.getCreateDateFrom() == null ? null : query.getCreateDateFrom().atStartOfDay())
                .lt(query.getCreateDateTo() != null, PrdProduct::getCreateTime,
                        query.getCreateDateTo() == null ? null : query.getCreateDateTo().plusDays(1).atStartOfDay())
                .orderByDesc(PrdProduct::getCreateTime)
                .orderByDesc(PrdProduct::getId);
        if (!UserContextHolder.isSuperAdmin()) {
            wrapper.eq(PrdProduct::getOwnerUserId, userId);
        }
        return wrapper;
    }

    private List<ProductVO> toVOList(List<PrdProduct> products) {
        if (products == null || products.isEmpty()) {
            return List.of();
        }
        boolean templateAvailable = isTemplateAvailable(products);
        Map<Long, String> typeNames = loadTypeNames(products);
        Map<Long, String> catalogNames = loadCatalogNames(products);
        List<ProductVO> result = new ArrayList<>(products.size());
        for (PrdProduct product : products) {
            result.add(buildVO(product, typeNames.get(product.getProdTypeId()),
                    catalogNames.get(product.getCatalogId()), templateAvailable));
        }
        return result;
    }

    private ProductVO buildVO(PrdProduct product, String prodTypeName, String catalogName,
                              boolean templateAvailable) {
        ProductVO vo = productConvert.toVO(product);
        vo.setProdTypeName(prodTypeName);
        vo.setCatalogName(catalogName);
        vo.setActions(resolveActions(product.getProdStatus(), templateAvailable));
        return vo;
    }

    /**
     * 可执行动作随产品状态动态显隐；「提交审批」仅待审批且存在可用模板时出现（11.3）。
     */
    private List<String> resolveActions(String prodStatus, boolean templateAvailable) {
        ProductStatus status = ProductStatus.parse(prodStatus);
        if (status == null) {
            return List.of();
        }
        List<String> actions = new ArrayList<>();
        switch (status) {
            case DRAFT -> {
                actions.add(ProductAction.EDIT.name());
                actions.add(ProductAction.FILE_MANAGE.name());
            }
            case DECLARE_PENDING -> actions.add(ProductAction.FILE_MANAGE.name());
            case DECLARE_APPROVED, ISSUE_FILLING -> {
                actions.add(ProductAction.ISSUE_FILL.name());
                actions.add(ProductAction.FILE_MANAGE.name());
            }
            case ISSUE_PENDING -> actions.add(ProductAction.FILE_MANAGE.name());
            case ISSUE_APPROVED -> {
                actions.add(ProductAction.SHELF.name());
                actions.add(ProductAction.FILE_MANAGE.name());
            }
            case ON_SHELF -> {
                actions.add(ProductAction.UNSHELF.name());
                actions.add(ProductAction.CHANGE.name());
                actions.add(ProductAction.FILE_MANAGE.name());
            }
            case OFF_SHELF -> {
                actions.add(ProductAction.SHELF.name());
                actions.add(ProductAction.CHANGE.name());
                actions.add(ProductAction.FILE_MANAGE.name());
            }
            case EXPIRED, CHANGING -> actions.add(ProductAction.FILE_MANAGE.name());
            case PENDING_APPROVAL -> {
                if (templateAvailable) {
                    actions.add(ProductAction.SUBMIT_APPROVAL.name());
                }
                actions.add(ProductAction.FILE_MANAGE.name());
            }
        }
        return actions;
    }

    /**
     * 审批模板可用性：仅当存在待审批产品时查询，模板服务不可用时按不可用处理并告警。
     */
    private boolean isTemplateAvailable(List<PrdProduct> products) {
        boolean hasPendingApproval = products.stream()
                .anyMatch(product -> ProductStatus.PENDING_APPROVAL.name().equals(product.getProdStatus()));
        return hasPendingApproval && isTemplateAvailable();
    }

    private boolean isTemplateAvailable() {
        try {
            return productApprovalGateway.hasEnabledFlow();
        } catch (RuntimeException ex) {
            log.warn("查询可用审批模板失败：{}", ex.getMessage());
            return false;
        }
    }

    private Map<Long, String> loadTypeNames(List<PrdProduct> products) {
        Set<Long> ids = new LinkedHashSet<>();
        for (PrdProduct product : products) {
            if (product.getProdTypeId() != null) {
                ids.add(product.getProdTypeId());
            }
        }
        Map<Long, String> names = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        for (PrdType type : prdTypeMapper.selectBatchIds(ids)) {
            names.put(type.getId(), type.getProdTypeName());
        }
        return names;
    }

    private Map<Long, String> loadCatalogNames(List<PrdProduct> products) {
        Set<Long> ids = new LinkedHashSet<>();
        for (PrdProduct product : products) {
            if (product.getCatalogId() != null) {
                ids.add(product.getCatalogId());
            }
        }
        Map<Long, String> names = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        for (PrdCatalog catalog : prdCatalogMapper.selectBatchIds(ids)) {
            names.put(catalog.getId(), catalog.getCatalogName());
        }
        return names;
    }

    /**
     * 申报表单分组：由产品快照的字段定义驱动，未保存字段以空值回显。
     */
    private List<ProductFieldGroupVO> buildGroups(PrdProduct product) {
        List<PrdFieldDef> defs = prdFieldDefMapper.selectByTypeAndVersion(product.getProdTypeId(),
                product.getFieldVersion());
        Map<String, String> baseValues = ProductFieldSupport.collectBaseValues(product);
        Map<String, String> extValues = loadExtValues(product.getId());
        Map<String, ProductFieldGroupVO> groups = new LinkedHashMap<>();
        for (PrdFieldDef def : defs) {
            if (!FieldStage.DECLARE.name().equals(def.getStage())) {
                continue;
            }
            String groupName = StringUtils.hasText(def.getGroupName()) ? def.getGroupName() : "其他";
            ProductFieldGroupVO group = groups.computeIfAbsent(groupName, key -> {
                ProductFieldGroupVO created = new ProductFieldGroupVO();
                created.setGroupName(key);
                created.setFields(new ArrayList<>());
                return created;
            });
            ProductFieldVO field = new ProductFieldVO();
            field.setFieldCode(def.getFieldCode());
            field.setFieldName(def.getFieldName());
            field.setDataType(def.getDataType());
            field.setStage(def.getStage());
            field.setGroupName(def.getGroupName());
            field.setRequiredFlag(def.getRequiredFlag());
            field.setDictTypeCode(def.getDictTypeCode());
            field.setValidateRule(def.getValidateRule());
            field.setSortNo(def.getSortNo());
            field.setFieldValue(baseValues.containsKey(def.getFieldCode())
                    ? baseValues.get(def.getFieldCode()) : extValues.get(def.getFieldCode()));
            group.getFields().add(field);
        }
        return new ArrayList<>(groups.values());
    }

    private List<ProductChannelVO> listChannels(Long productId) {
        List<ProductChannelVO> channels = new ArrayList<>();
        for (PrdProductChannel channel : prdProductChannelMapper.selectByProduct(productId)) {
            ProductChannelVO vo = new ProductChannelVO();
            vo.setChannelCode(channel.getChannelCode());
            vo.setChannelName(channel.getChannelName());
            vo.setPublishStatus(channel.getPublishStatus());
            vo.setPublishTime(channel.getPublishTime());
            channels.add(vo);
        }
        return channels;
    }

    private Map<String, String> loadExtValues(Long productId) {
        Map<String, String> values = new LinkedHashMap<>();
        for (PrdProductExt ext : prdProductExtMapper.selectByProduct(productId)) {
            if (ext.getFieldValue() != null) {
                values.put(ext.getFieldCode(), ext.getFieldValue());
            }
        }
        return values;
    }

    /**
     * 申报提交时的有效字段值：扩展要素为准，基础信息以主表冗余列为准。
     */
    private Map<String, String> effectiveValues(PrdProduct product) {
        Map<String, String> values = new LinkedHashMap<>(loadExtValues(product.getId()));
        values.putAll(ProductFieldSupport.collectBaseValues(product));
        return values;
    }

    private List<PrdFieldDef> loadDeclareDefs(PrdProduct product) {
        List<PrdFieldDef> declareDefs = new ArrayList<>();
        for (PrdFieldDef def : prdFieldDefMapper.selectByTypeAndVersion(product.getProdTypeId(),
                product.getFieldVersion())) {
            if (FieldStage.DECLARE.name().equals(def.getStage())) {
                declareDefs.add(def);
            }
        }
        return declareDefs;
    }

    /**
     * 审批单文件内容：产品基础信息与申报要素清单（格式说明书未定义，按纯文本生成，见 [待确认]）。
     */
    private String buildApprovalSheet(PrdProduct product, List<PrdFieldDef> defs, Map<String, String> values) {
        StringBuilder content = new StringBuilder();
        content.append("产品申报审批单\n");
        content.append("产品代码：").append(product.getProdCode()).append('\n');
        content.append("产品名称：").append(product.getProdName()).append('\n');
        content.append("产品类型：").append(product.getProdTypeCode()).append('\n');
        content.append("字段定义版本：").append(product.getFieldVersion()).append('\n');
        for (PrdFieldDef def : defs) {
            String value = values.get(def.getFieldCode());
            content.append(StringUtils.hasText(def.getGroupName()) ? def.getGroupName() : "其他")
                    .append(" / ")
                    .append(def.getFieldName())
                    .append("：")
                    .append(value == null ? "" : value)
                    .append('\n');
        }
        return content.toString();
    }

    private String buildApprovalFileName(PrdProduct product) {
        return product.getProdName() + "-申报审批单.txt";
    }

    private ApprovalSubmitCommand buildSubmitCommand(PrdProduct product, Long userId) {
        ApprovalSubmitCommand command = new ApprovalSubmitCommand();
        command.setModuleCode(ProductConstants.MODULE_CODE);
        command.setBizType(ProductConstants.BIZ_TYPE_DECLARE);
        command.setBizId(String.valueOf(product.getId()));
        command.setBizNo(product.getProdCode());
        command.setBizTitle(product.getProdName());
        command.setUrgency(DEFAULT_URGENCY);
        command.setSubmitUserId(userId);
        return command;
    }

    private ProductSubmitResultVO buildResult(Long productId, String prodStatus, ApprovalInstanceDTO instance,
                                              Long fileId) {
        ProductSubmitResultVO result = new ProductSubmitResultVO();
        result.setProductId(productId);
        result.setProdStatus(prodStatus);
        result.setApprovalFileId(fileId);
        if (instance != null) {
            result.setInstanceId(instance.getId());
            result.setInstanceNo(instance.getInstanceNo());
            result.setApprovalStatus(instance.getStatus());
        }
        return result;
    }

    private PrdType requireEnabledType(Long prodTypeId) {
        PrdType type = prodTypeId == null ? null : prdTypeMapper.selectById(prodTypeId);
        if (type == null) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_NOT_FOUND);
        }
        if (!EnableStatus.ENABLED.name().equals(type.getStatus())) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_DISABLED);
        }
        return type;
    }

    private PrdProduct requireProduct(Long productId) {
        PrdProduct product = productId == null ? null : prdProductMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private Long requireUser() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
