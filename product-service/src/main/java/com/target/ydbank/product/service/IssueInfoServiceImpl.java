package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.GenDetailVO;
import com.target.ydbank.product.dto.IssueAttachmentVO;
import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.IssueInfoVO;
import com.target.ydbank.product.dto.IssueSaveDTO;
import com.target.ydbank.product.dto.ProductFieldGroupVO;
import com.target.ydbank.product.dto.ProductFieldVO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdGenBatch;
import com.target.ydbank.product.entity.PrdGenDetail;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.AttachmentSource;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldStage;
import com.target.ydbank.product.enums.GenBatchStatus;
import com.target.ydbank.product.enums.GenDetailStatus;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdGenBatchMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.IssueCompletenessEngine;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFieldSupport;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.ProductFileRegistry;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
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
 * 产品发行信息补充实现。
 * <p>
 * 关键约束：完整性判定依据字段定义必填清单与校验规则（R-025）；仅完整后可生成或上传附件（R-026）；
 * 完整后申报基础信息锁定（R-027）；附件批量生成异步执行并支持续生成（R-028）；
 * 信息与必需附件齐备方可提交发行审批；写操作携带幂等键（R-035），状态流转条件更新（R-034）。
 */
@Service
public class IssueInfoServiceImpl implements IssueInfoService {

    /** 分组保存幂等业务类型 */
    private static final String BIZ_TYPE_SAVE = "PRODUCT_ISSUE_SAVE";

    /** 单附件生成幂等业务类型 */
    private static final String BIZ_TYPE_GENERATE = "PRODUCT_ISSUE_ATTACHMENT_GENERATE";

    /** 全部附件生成幂等业务类型 */
    private static final String BIZ_TYPE_GENERATE_ALL = "PRODUCT_ISSUE_ATTACHMENT_GENERATE_ALL";

    /** 上传附件幂等业务类型 */
    private static final String BIZ_TYPE_UPLOAD = "PRODUCT_ISSUE_ATTACHMENT_UPLOAD";

    /** 续生成幂等业务类型 */
    private static final String BIZ_TYPE_RETRY = "PRODUCT_ISSUE_ATTACHMENT_RETRY";

    /** 发行审批提交幂等业务类型 */
    private static final String BIZ_TYPE_SUBMIT = "PRODUCT_ISSUE_SUBMIT";

    /** 批次生成类型：上传登记 */
    private static final String GEN_TYPE_UPLOAD = "UPLOAD";

    /** 默认紧急程度 */
    private static final String DEFAULT_URGENCY = "NORMAL";

    /** 审批实例状态：待提交（无可用模板） */
    private static final String APPROVAL_PENDING_SUBMIT = "PENDING_SUBMIT";

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final PrdFieldDefMapper prdFieldDefMapper;

    private final PrdGenBatchMapper prdGenBatchMapper;

    private final PrdGenDetailMapper prdGenDetailMapper;

    private final ProductApprovalGateway productApprovalGateway;

    private final ProductApprovalSynchronizer productApprovalSynchronizer;

    private final ProductFileGateway productFileGateway;

    private final ProductFileRegistry productFileRegistry;

    private final IssueCompletenessEngine issueCompletenessEngine;

    private final ProductAttachmentGenerateWorker attachmentGenerateWorker;

    private final TaskExecutor taskExecutor;

    private final StringRedisTemplate redisTemplate;

    public IssueInfoServiceImpl(PrdProductMapper prdProductMapper, PrdProductExtMapper prdProductExtMapper,
                                PrdTypeMapper prdTypeMapper,
                                PrdAttachTypeMapper prdAttachTypeMapper, PrdFieldDefMapper prdFieldDefMapper,
                                PrdGenBatchMapper prdGenBatchMapper, PrdGenDetailMapper prdGenDetailMapper,
                                ProductApprovalGateway productApprovalGateway,
                                ProductApprovalSynchronizer productApprovalSynchronizer,
                                ProductFileGateway productFileGateway, ProductFileRegistry productFileRegistry,
                                IssueCompletenessEngine issueCompletenessEngine,
                                ProductAttachmentGenerateWorker attachmentGenerateWorker,
                                @Qualifier("attachmentGenerateExecutor") TaskExecutor taskExecutor,
                                StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.prdFieldDefMapper = prdFieldDefMapper;
        this.prdGenBatchMapper = prdGenBatchMapper;
        this.prdGenDetailMapper = prdGenDetailMapper;
        this.productApprovalGateway = productApprovalGateway;
        this.productApprovalSynchronizer = productApprovalSynchronizer;
        this.productFileGateway = productFileGateway;
        this.productFileRegistry = productFileRegistry;
        this.issueCompletenessEngine = issueCompletenessEngine;
        this.attachmentGenerateWorker = attachmentGenerateWorker;
        this.taskExecutor = taskExecutor;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public IssueInfoVO get(Long productId) {
        PrdProduct product = requireAccessible(productId);
        productApprovalSynchronizer.sync(product);
        enterIssueFilling(product);
        IssueCompletenessVO completeness = checkCompleteness(product);
        List<String> missingAttachments = missingRequiredAttachments(product);
        IssueInfoVO vo = new IssueInfoVO();
        vo.setProductId(product.getId());
        vo.setProdCode(product.getProdCode());
        vo.setProdName(product.getProdName());
        vo.setProdTypeName(loadTypeName(product.getProdTypeId()));
        vo.setProdStatus(product.getProdStatus());
        vo.setFieldVersion(product.getFieldVersion());
        vo.setIssueCompleteFlag(product.getIssueCompleteFlag());
        vo.setBaseInfoLocked(Integer.valueOf(1).equals(product.getIssueCompleteFlag()));
        vo.setFillable(isFillable(product));
        vo.setAttachmentEnabled(completeness.isComplete());
        vo.setMissingRequiredAttachments(missingAttachments);
        vo.setSubmitEnabled(completeness.isComplete() && missingAttachments.isEmpty()
                && ProductStatus.ISSUE_FILLING.name().equals(product.getProdStatus()));
        vo.setGroups(buildGroups(product));
        vo.setCompleteness(completeness);
        vo.setAttachments(listAttachments(product));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IssueCompletenessVO save(Long productId, IssueSaveDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_SAVE, idempotentKey, () -> doSave(productId, dto));
    }

    @Override
    public IssueCompletenessVO completeness(Long productId) {
        return checkCompleteness(requireAccessible(productId));
    }

    @Override
    public GenBatchVO generateAttachment(Long productId, AttachmentGenerateDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_GENERATE, idempotentKey, () -> doGenerateAttachment(productId, dto));
    }

    @Override
    public GenBatchVO generateAllAttachments(Long productId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_GENERATE_ALL, idempotentKey, () -> doGenerateAll(productId));
    }

    @Override
    public Long uploadAttachment(Long productId, AttachmentUploadDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_UPLOAD, idempotentKey, () -> doUpload(productId, dto));
    }

    @Override
    public GenBatchVO getBatch(Long productId, Long batchId) {
        requireAccessible(productId);
        PrdGenBatch batch = requireBatch(productId, batchId);
        return toBatchVO(batch, prdGenDetailMapper.selectByBatch(batchId));
    }

    @Override
    public GenBatchVO retryBatch(Long productId, Long batchId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_RETRY, idempotentKey, () -> doRetry(productId, batchId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductSubmitResultVO submit(Long productId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_SUBMIT, idempotentKey, () -> doSubmit(productId, idempotentKey));
    }

    /**
     * 分组保存：仅发行阶段字段可写，保存后即时判定完整性并在完整时置位锁定标志（R-025、R-027）。
     */
    private IssueCompletenessVO doSave(Long productId, IssueSaveDTO dto) {
        Long userId = requireUser();
        PrdProduct product = requireAccessible(productId);
        requireFillable(product);
        enterIssueFilling(product);
        List<PrdFieldDef> issueDefs = issueDefs(product);
        Map<String, PrdFieldDef> defIndex = ProductFieldSupport.indexByCode(issueDefs);
        Map<String, String> values = ProductFieldSupport.toValueMap(dto.getFields());
        ProductFieldSupport.assertInSnapshot(defIndex, values);
        ProductFieldSupport.validateValues(defIndex, values);
        saveExtValues(productId, defIndex, values);
        IssueCompletenessVO completeness = checkCompleteness(product);
        if (completeness.isComplete()) {
            prdProductMapper.casMarkIssueComplete(productId, userId);
            product.setIssueCompleteFlag(1);
        }
        return completeness;
    }

    /**
     * 单个附件生成：完整性门禁后建单，同步执行并返回批次进度（R-026）。
     */
    private GenBatchVO doGenerateAttachment(Long productId, AttachmentGenerateDTO dto) {
        Long userId = requireUser();
        PrdProduct product = requireAccessible(productId);
        assertIssueComplete(product);
        PrdAttachType attachType = requireAttachType(product.getProdTypeId(), dto.getAttachCode());
        if (!Integer.valueOf(1).equals(attachType.getGenerableFlag())) {
            throw new BizException(ErrorCode.PRODUCT_ATTACHMENT_TYPE_NOT_GENERABLE);
        }
        PrdGenBatch batch = createBatch(product, ProductAttachmentGenerateWorker.GEN_TYPE_ATTACHMENT, 1, userId);
        createDetail(batch, product, attachType, AttachmentSource.GENERATED);
        attachmentGenerateWorker.process(batch.getId());
        return toBatchVO(prdGenBatchMapper.selectById(batch.getId()),
                prdGenDetailMapper.selectByBatch(batch.getId()));
    }

    /**
     * 一键生成全部附件：异步批次，接口立即返回批次号供页面轮询（R-028）。
     */
    private GenBatchVO doGenerateAll(Long productId) {
        Long userId = requireUser();
        PrdProduct product = requireAccessible(productId);
        assertIssueComplete(product);
        List<PrdAttachType> attachTypes = listAttachTypes(product.getProdTypeId()).stream()
                .filter(type -> Integer.valueOf(1).equals(type.getGenerableFlag()))
                .toList();
        if (attachTypes.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "该产品类型无可生成的附件");
        }
        PrdGenBatch batch = createBatch(product, ProductAttachmentGenerateWorker.GEN_TYPE_ATTACHMENT,
                attachTypes.size(), userId);
        for (PrdAttachType attachType : attachTypes) {
            createDetail(batch, product, attachType, AttachmentSource.GENERATED);
        }
        taskExecutor.execute(() -> attachmentGenerateWorker.process(batch.getId()));
        return toBatchVO(batch, prdGenDetailMapper.selectByBatch(batch.getId()));
    }

    /**
     * 上传附件登记：仅登记已直传文件元信息，完整性门禁与单附件生成一致（R-026、R-031）。
     */
    private Long doUpload(Long productId, AttachmentUploadDTO dto) {
        Long userId = requireUser();
        PrdProduct product = requireAccessible(productId);
        assertIssueComplete(product);
        PrdAttachType attachType = requireAttachType(product.getProdTypeId(), dto.getAttachCode());
        Long fileId = productFileGateway.registerAttachmentFile(dto, productId, product.getProdCode());
        PrdGenBatch batch = createBatch(product, GEN_TYPE_UPLOAD, 1, userId);
        LocalDateTime now = LocalDateTime.now();
        PrdGenDetail detail = new PrdGenDetail();
        detail.setId(IdWorker.getId());
        detail.setBatchId(batch.getId());
        detail.setProductId(productId);
        detail.setAttachTypeId(attachType.getId());
        detail.setAttachCode(attachType.getAttachCode());
        detail.setTargetType(AttachmentSource.UPLOADED.name());
        detail.setFileId(fileId);
        detail.setStatus(GenDetailStatus.SUCCESS.name());
        detail.setRetryCount(0);
        detail.setStartTime(now);
        detail.setEndTime(now);
        detail.setRemark(dto.getFileName());
        prdGenDetailMapper.insert(detail);
        productFileRegistry.register(productId,
                ProductConstants.FILE_CODE_ATTACHMENT + productId + "_" + attachType.getAttachCode(),
                dto.getFileName(), ProductFileType.ATTACHMENT, attachType.getAttachCode(),
                AttachmentSource.UPLOADED.name(), fileId);
        batch.setSuccessCount(1);
        batch.setFailCount(0);
        batch.setStatus(GenBatchStatus.SUCCESS.name());
        batch.setStartTime(now);
        batch.setEndTime(now);
        prdGenBatchMapper.updateById(batch);
        return detail.getId();
    }

    /**
     * 续生成：失败明细复位后异步重跑（R-028）。
     */
    private GenBatchVO doRetry(Long productId, Long batchId) {
        Long userId = requireUser();
        requireAccessible(productId);
        PrdGenBatch batch = requireBatch(productId, batchId);
        if (!GenBatchStatus.PARTIAL.name().equals(batch.getStatus())
                && !GenBatchStatus.FAILED.name().equals(batch.getStatus())) {
            throw new BizException(ErrorCode.PRODUCT_GEN_BATCH_RETRY_FORBIDDEN);
        }
        prdGenDetailMapper.resetFailedByBatch(batchId, userId);
        batch.setStatus(GenBatchStatus.PENDING.name());
        batch.setStartTime(null);
        batch.setEndTime(null);
        batch.setFailCount(0);
        prdGenBatchMapper.updateById(batch);
        taskExecutor.execute(() -> attachmentGenerateWorker.process(batchId));
        return toBatchVO(batch, prdGenDetailMapper.selectByBatch(batchId));
    }

    /**
     * 提交发行审批：完整性、必需附件齐备后生成审批单并启动审批流。
     */
    private ProductSubmitResultVO doSubmit(Long productId, String idempotentKey) {
        Long userId = requireUser();
        PrdProduct product = requireAccessible(productId);
        if (!ProductStatus.ISSUE_FILLING.name().equals(product.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_ISSUE_SUBMIT_FORBIDDEN);
        }
        IssueCompletenessVO completeness = checkCompleteness(product);
        if (!completeness.isComplete()) {
            throw new BizException(ErrorCode.PRODUCT_ISSUE_INCOMPLETE,
                    joinIncompleteFieldNames(completeness));
        }
        assertRequiredAttachments(product);
        Long fileId = productFileGateway.generateIssueApprovalFile(product.getProdName() + "-发行审批单.txt",
                buildIssueApprovalSheet(product), productId, product.getProdCode());
        productFileRegistry.register(productId, ProductConstants.FILE_CODE_ISSUE_APPROVAL + productId,
                product.getProdName() + "-发行审批单.txt", ProductFileType.APPROVAL, null,
                AttachmentSource.GENERATED.name(), fileId);
        if (prdProductMapper.casUpdateStatus(productId, ProductStatus.ISSUE_FILLING.name(),
                ProductStatus.ISSUE_PENDING.name(), null, userId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        ApprovalInstanceDTO instance = productApprovalGateway.submit(buildSubmitCommand(product, userId),
                idempotentKey);
        // 提交审批即形成引用，此后文件不可删除（R-032）
        productFileRegistry.markReferenced(productId);
        String prodStatus = ProductStatus.ISSUE_PENDING.name();
        if (instance != null && APPROVAL_PENDING_SUBMIT.equals(instance.getStatus())
                && prdProductMapper.casUpdateStatus(productId, ProductStatus.ISSUE_PENDING.name(),
                ProductStatus.PENDING_APPROVAL.name(), null, userId) > 0) {
            prodStatus = ProductStatus.PENDING_APPROVAL.name();
        }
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

    /**
     * 进入发行补充中：申报通过后首次进入发行页面或保存时推进状态（附录 B.1）。
     */
    private void enterIssueFilling(PrdProduct product) {
        if (!ProductStatus.DECLARE_APPROVED.name().equals(product.getProdStatus())) {
            return;
        }
        if (prdProductMapper.casUpdateStatus(product.getId(), ProductStatus.DECLARE_APPROVED.name(),
                ProductStatus.ISSUE_FILLING.name(), null, UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        product.setProdStatus(ProductStatus.ISSUE_FILLING.name());
    }

    /**
     * 完整性判定：发行阶段启用的字段定义 + 已保存要素取值。
     */
    private IssueCompletenessVO checkCompleteness(PrdProduct product) {
        return issueCompletenessEngine.check(issueDefs(product), effectiveValues(product));
    }

    /**
     * 附件生成/上传门禁：发行信息必须完整（R-026）。
     */
    private void assertIssueComplete(PrdProduct product) {
        if (!checkCompleteness(product).isComplete()) {
            throw new BizException(ErrorCode.PRODUCT_ATTACHMENT_FORBIDDEN);
        }
    }

    /**
     * 必需附件齐备校验：附件类型中必需项均需存在成功附件记录。
     */
    private void assertRequiredAttachments(PrdProduct product) {
        List<String> missing = missingRequiredAttachments(product);
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_ATTACHMENT_REQUIRED_MISSING, String.join("、", missing));
        }
    }

    /**
     * 未齐备的必需附件名称：必需附件类型均需存在成功附件记录（R-026）。
     */
    private List<String> missingRequiredAttachments(PrdProduct product) {
        List<PrdAttachType> required = listAttachTypes(product.getProdTypeId()).stream()
                .filter(type -> Integer.valueOf(1).equals(type.getRequiredFlag()))
                .toList();
        if (required.isEmpty()) {
            return List.of();
        }
        Set<Long> present = new LinkedHashSet<>();
        for (PrdGenDetail detail : prdGenDetailMapper.selectSuccessByProduct(product.getId())) {
            if (detail.getAttachTypeId() != null) {
                present.add(detail.getAttachTypeId());
            }
        }
        List<String> missing = new ArrayList<>();
        for (PrdAttachType type : required) {
            if (!present.contains(type.getId())) {
                missing.add(type.getAttachName());
            }
        }
        return missing;
    }

    /**
     * 产品类型名称：仅供页面顶部只读展示，类型缺失时回退编码。
     */
    private String loadTypeName(Long prodTypeId) {
        PrdType type = prodTypeId == null ? null : prdTypeMapper.selectById(prodTypeId);
        return type == null ? null : type.getProdTypeName();
    }

    private String joinIncompleteFieldNames(IssueCompletenessVO completeness) {
        List<String> names = new ArrayList<>();
        completeness.getItems().forEach(item -> names.add(item.getFieldName()));
        return String.join("、", names);
    }

    /**
     * 附件清单：附件类型与当前可用文件（按附件编码取最新成功记录）。
     */
    private List<IssueAttachmentVO> listAttachments(PrdProduct product) {
        Map<String, PrdGenDetail> latest = new LinkedHashMap<>();
        for (PrdGenDetail detail : prdGenDetailMapper.selectSuccessByProduct(product.getId())) {
            latest.putIfAbsent(detail.getAttachCode(), detail);
        }
        List<IssueAttachmentVO> attachments = new ArrayList<>();
        for (PrdAttachType type : listAttachTypes(product.getProdTypeId())) {
            IssueAttachmentVO vo = new IssueAttachmentVO();
            vo.setAttachTypeId(type.getId());
            vo.setAttachCode(type.getAttachCode());
            vo.setAttachName(type.getAttachName());
            vo.setRequiredFlag(type.getRequiredFlag());
            vo.setGenerableFlag(type.getGenerableFlag());
            PrdGenDetail detail = latest.get(type.getAttachCode());
            if (detail != null) {
                vo.setFileId(detail.getFileId());
                vo.setSourceType(detail.getTargetType());
                vo.setUpdateTime(detail.getEndTime() == null ? detail.getUpdateTime() : detail.getEndTime());
            }
            attachments.add(vo);
        }
        return attachments;
    }

    /**
     * 发行分组字段：由产品快照字段定义驱动，未保存字段以空值回显。
     */
    private List<ProductFieldGroupVO> buildGroups(PrdProduct product) {
        Map<String, String> baseValues = ProductFieldSupport.collectBaseValues(product);
        Map<String, String> extValues = loadExtValues(product.getId());
        Map<String, ProductFieldGroupVO> groups = new LinkedHashMap<>();
        for (PrdFieldDef def : issueDefs(product)) {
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

    /**
     * 发行审批单内容：产品基础信息与发行要素清单（格式说明书未定义，按纯文本生成，见 [待确认]）。
     */
    private String buildIssueApprovalSheet(PrdProduct product) {
        Map<String, String> values = effectiveValues(product);
        StringBuilder content = new StringBuilder();
        content.append("产品发行审批单\n");
        content.append("产品代码：").append(product.getProdCode()).append('\n');
        content.append("产品名称：").append(product.getProdName()).append('\n');
        content.append("产品类型：").append(product.getProdTypeCode()).append('\n');
        content.append("字段定义版本：").append(product.getFieldVersion()).append('\n');
        for (PrdFieldDef def : issueDefs(product)) {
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

    private ApprovalSubmitCommand buildSubmitCommand(PrdProduct product, Long userId) {
        ApprovalSubmitCommand command = new ApprovalSubmitCommand();
        command.setModuleCode(ProductConstants.MODULE_CODE);
        command.setBizType(ProductConstants.BIZ_TYPE_ISSUE);
        command.setBizId(String.valueOf(product.getId()));
        command.setBizNo(product.getProdCode());
        command.setBizTitle(product.getProdName());
        command.setUrgency(DEFAULT_URGENCY);
        command.setSubmitUserId(userId);
        return command;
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
            } catch (org.springframework.dao.DuplicateKeyException ex) {
                prdProductExtMapper.updateValue(productId, entry.getKey(), entry.getValue(), operatorId);
            }
        }
    }

    private PrdGenBatch createBatch(PrdProduct product, String genType, int totalCount, Long userId) {
        PrdGenBatch batch = new PrdGenBatch();
        batch.setId(IdWorker.getId());
        batch.setBatchNo("PB" + IdWorker.getId());
        batch.setBizType(ProductConstants.BIZ_TYPE_ATTACHMENT);
        batch.setProductId(product.getId());
        batch.setGenType(genType);
        batch.setTotalCount(totalCount);
        batch.setSuccessCount(0);
        batch.setFailCount(0);
        batch.setStatus(GenBatchStatus.PENDING.name());
        batch.setRemark("操作人：" + userId);
        prdGenBatchMapper.insert(batch);
        return batch;
    }

    private void createDetail(PrdGenBatch batch, PrdProduct product, PrdAttachType attachType,
                              AttachmentSource source) {
        PrdGenDetail detail = new PrdGenDetail();
        detail.setId(IdWorker.getId());
        detail.setBatchId(batch.getId());
        detail.setProductId(product.getId());
        detail.setAttachTypeId(attachType.getId());
        detail.setAttachCode(attachType.getAttachCode());
        detail.setTargetType(source.name());
        detail.setStatus(GenDetailStatus.PENDING.name());
        detail.setRetryCount(0);
        prdGenDetailMapper.insert(detail);
    }

    private GenBatchVO toBatchVO(PrdGenBatch batch, List<PrdGenDetail> details) {
        GenBatchVO vo = new GenBatchVO();
        vo.setId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setStatus(batch.getStatus());
        vo.setTotalCount(batch.getTotalCount());
        vo.setSuccessCount(batch.getSuccessCount());
        vo.setFailCount(batch.getFailCount());
        vo.setStartTime(batch.getStartTime());
        vo.setEndTime(batch.getEndTime());
        List<GenDetailVO> detailVOs = new ArrayList<>();
        for (PrdGenDetail detail : details) {
            GenDetailVO detailVO = new GenDetailVO();
            detailVO.setId(detail.getId());
            detailVO.setAttachCode(detail.getAttachCode());
            detailVO.setStatus(detail.getStatus());
            detailVO.setFileId(detail.getFileId());
            detailVO.setFailReason(detail.getFailReason());
            detailVO.setRetryCount(detail.getRetryCount());
            detailVO.setStartTime(detail.getStartTime());
            detailVO.setEndTime(detail.getEndTime());
            detailVOs.add(detailVO);
        }
        vo.setDetails(detailVOs);
        return vo;
    }

    private List<PrdAttachType> listAttachTypes(Long prodTypeId) {
        return prdAttachTypeMapper.selectList(Wrappers.<PrdAttachType>lambdaQuery()
                .eq(PrdAttachType::getProdTypeId, prodTypeId)
                .eq(PrdAttachType::getStatus, EnableStatus.ENABLED.name())
                .orderByAsc(PrdAttachType::getSortNo)
                .orderByAsc(PrdAttachType::getId));
    }

    private PrdAttachType requireAttachType(Long prodTypeId, String attachCode) {
        List<PrdAttachType> types = prdAttachTypeMapper.selectList(Wrappers.<PrdAttachType>lambdaQuery()
                .eq(PrdAttachType::getProdTypeId, prodTypeId)
                .eq(PrdAttachType::getAttachCode, attachCode)
                .eq(PrdAttachType::getStatus, EnableStatus.ENABLED.name()));
        if (types.isEmpty()) {
            throw new BizException(ErrorCode.ATTACH_TYPE_NOT_FOUND);
        }
        return types.get(0);
    }

    private List<PrdFieldDef> issueDefs(PrdProduct product) {
        List<PrdFieldDef> issueDefs = new ArrayList<>();
        for (PrdFieldDef def : prdFieldDefMapper.selectByTypeAndVersion(product.getProdTypeId(),
                product.getFieldVersion())) {
            if (FieldStage.ISSUE.name().equals(def.getStage())) {
                issueDefs.add(def);
            }
        }
        return issueDefs;
    }

    private Map<String, String> effectiveValues(PrdProduct product) {
        Map<String, String> values = new LinkedHashMap<>(loadExtValues(product.getId()));
        values.putAll(ProductFieldSupport.collectBaseValues(product));
        return values;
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

    private void requireFillable(PrdProduct product) {
        if (!isFillable(product)) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
    }

    /**
     * 发行信息可编辑状态：仅申报通过（首次进入）与发行补充中可写。
     */
    private boolean isFillable(PrdProduct product) {
        ProductStatus status = ProductStatus.parse(product.getProdStatus());
        return status == ProductStatus.DECLARE_APPROVED || status == ProductStatus.ISSUE_FILLING;
    }

    private PrdGenBatch requireBatch(Long productId, Long batchId) {
        PrdGenBatch batch = batchId == null ? null : prdGenBatchMapper.selectById(batchId);
        if (batch == null || !productId.equals(batch.getProductId())) {
            throw new BizException(ErrorCode.PRODUCT_GEN_BATCH_NOT_FOUND);
        }
        return batch;
    }

    private PrdProduct requireAccessible(Long productId) {
        Long userId = requireUser();
        PrdProduct product = productId == null ? null : prdProductMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (!UserContextHolder.isSuperAdmin() && !userId.equals(product.getOwnerUserId())) {
            // 数据范围外统一按不存在处理，避免泄露产品信息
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
