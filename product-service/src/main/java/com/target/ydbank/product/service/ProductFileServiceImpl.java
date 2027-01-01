package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.ProductFileCatalogItemVO;
import com.target.ydbank.product.dto.ProductFileCatalogVO;
import com.target.ydbank.product.dto.ProductFileQueryDTO;
import com.target.ydbank.product.dto.ProductFileVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductFile;
import com.target.ydbank.product.enums.AttachmentSource;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.ProductFileCatalogStatus;
import com.target.ydbank.product.enums.ProductFileStatus;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductFileMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 产品文件管理实现。
 * <p>
 * 生成与上传直接复用发行信息补充的批次机制（R-028），本服务负责文件清单、文件视图、删除、
 * 重新生成与预览下载；依据 R-032，同名文件生成新版本、被审批引用的文件不可删除；
 * 附件仅在发行信息完整后可生成或上传（R-026）。
 */
@Service
public class ProductFileServiceImpl implements ProductFileService {

    /** 删除文件幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PRODUCT_FILE_DELETE";

    /** 重新生成幂等业务类型 */
    private static final String BIZ_TYPE_REGENERATE = "PRODUCT_FILE_REGENERATE";

    /** 附件生成 / 上传 / 重新生成受限原因（R-026） */
    private static final String ISSUE_INCOMPLETE_REASON = "发行信息补充完整后方可生成或上传附件";

    /** 申报审批单文件名后缀 */
    private static final String DECLARE_APPROVAL_FILE_SUFFIX = "-申报审批单.txt";

    /** 发行审批单文件名后缀 */
    private static final String ISSUE_APPROVAL_FILE_SUFFIX = "-发行审批单.txt";

    private final PrdProductMapper prdProductMapper;

    private final PrdProductFileMapper prdProductFileMapper;

    private final PrdGenDetailMapper prdGenDetailMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final ProductFileGateway productFileGateway;

    private final IssueInfoService issueInfoService;

    private final StringRedisTemplate redisTemplate;

    public ProductFileServiceImpl(PrdProductMapper prdProductMapper, PrdProductFileMapper prdProductFileMapper,
                                  PrdGenDetailMapper prdGenDetailMapper, PrdAttachTypeMapper prdAttachTypeMapper,
                                  ProductFileGateway productFileGateway, IssueInfoService issueInfoService,
                                  StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductFileMapper = prdProductFileMapper;
        this.prdGenDetailMapper = prdGenDetailMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.productFileGateway = productFileGateway;
        this.issueInfoService = issueInfoService;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public ProductFileCatalogVO catalog(Long productId) {
        PrdProduct product = requireAccessible(productId);
        boolean issueComplete = issueInfoService.completeness(productId).isComplete();
        Map<String, List<PrdProductFile>> versions = loadFileVersions(productId);
        List<ProductFileCatalogItemVO> items = new ArrayList<>();
        items.add(approvalItem(ProductConstants.FILE_CODE_DECLARE_APPROVAL + productId,
                product.getProdName() + DECLARE_APPROVAL_FILE_SUFFIX, versions));
        items.add(approvalItem(ProductConstants.FILE_CODE_ISSUE_APPROVAL + productId,
                product.getProdName() + ISSUE_APPROVAL_FILE_SUFFIX, versions));
        for (PrdAttachType attachType : listAttachTypes(product.getProdTypeId())) {
            items.add(attachmentItem(product, attachType, issueComplete, versions));
        }
        ProductFileCatalogVO vo = new ProductFileCatalogVO();
        vo.setProductId(product.getId());
        vo.setProdCode(product.getProdCode());
        vo.setProdName(product.getProdName());
        vo.setProdStatus(product.getProdStatus());
        vo.setIssueCompleteFlag(issueComplete ? 1 : 0);
        vo.setItems(items);
        return vo;
    }

    @Override
    public Page<ProductFileVO> page(ProductFileQueryDTO query) {
        requireAccessible(query.getProductId());
        Page<PrdProductFile> page = prdProductFileMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<PrdProductFile>lambdaQuery()
                        .eq(PrdProductFile::getProductId, query.getProductId())
                        .eq(StringUtils.hasText(query.getFileType()), PrdProductFile::getFileType,
                                query.getFileType())
                        .eq(StringUtils.hasText(query.getFileCode()), PrdProductFile::getFileCode,
                                query.getFileCode())
                        .eq(StringUtils.hasText(query.getStatus()), PrdProductFile::getStatus, query.getStatus())
                        .orderByAsc(PrdProductFile::getFileType)
                        .orderByAsc(PrdProductFile::getFileCode)
                        .orderByDesc(PrdProductFile::getVersionNo));
        Page<ProductFileVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public GenBatchVO generateAttachment(Long productId, AttachmentGenerateDTO dto, String idempotentKey) {
        requireAccessible(productId);
        return issueInfoService.generateAttachment(productId, dto, idempotentKey);
    }

    @Override
    public GenBatchVO generateAll(Long productId, String idempotentKey) {
        requireAccessible(productId);
        return issueInfoService.generateAllAttachments(productId, idempotentKey);
    }

    @Override
    public Long upload(Long productId, AttachmentUploadDTO dto, String idempotentKey) {
        requireAccessible(productId);
        return issueInfoService.uploadAttachment(productId, dto, idempotentKey);
    }

    @Override
    public GenBatchVO getBatch(Long productId, Long batchId) {
        requireAccessible(productId);
        return issueInfoService.getBatch(productId, batchId);
    }

    @Override
    public GenBatchVO retryBatch(Long productId, Long batchId, String idempotentKey) {
        requireAccessible(productId);
        return issueInfoService.retryBatch(productId, batchId, idempotentKey);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long productId, Long fileRecordId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            requireAccessible(productId);
            PrdProductFile file = requireFile(productId, fileRecordId);
            if (Integer.valueOf(1).equals(file.getRefFlag())) {
                throw new BizException(ErrorCode.PRODUCT_FILE_DELETE_FORBIDDEN);
            }
            prdProductFileMapper.logicDeleteById(file.getId(), UserContextHolder.get());
            prdGenDetailMapper.logicDeleteByFileId(productId, file.getFileId(), UserContextHolder.get());
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long regenerate(Long productId, Long fileRecordId, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_REGENERATE, idempotentKey, () -> {
            requireAccessible(productId);
            PrdProductFile file = requireFile(productId, fileRecordId);
            if (!ProductFileType.ATTACHMENT.name().equals(file.getFileType())
                    || !StringUtils.hasText(file.getAttachCode())) {
                throw new BizException(ErrorCode.PRODUCT_FILE_REGENERATE_FORBIDDEN);
            }
            AttachmentGenerateDTO dto = new AttachmentGenerateDTO();
            dto.setAttachCode(file.getAttachCode());
            issueInfoService.generateAttachment(productId, dto, idempotentKey);
            List<PrdProductFile> latest = prdProductFileMapper.selectList(Wrappers.<PrdProductFile>lambdaQuery()
                    .eq(PrdProductFile::getProductId, productId)
                    .eq(PrdProductFile::getFileCode, file.getFileCode())
                    .eq(PrdProductFile::getStatus, ProductFileStatus.ENABLED.name())
                    .orderByDesc(PrdProductFile::getVersionNo));
            if (latest.isEmpty() || latest.get(0).getVersionNo() <= file.getVersionNo()) {
                throw new BizException(ErrorCode.PRODUCT_APPROVAL_FILE_FAILED, "文件重新生成失败");
            }
            return latest.get(0).getFileId();
        });
    }

    @Override
    public String preview(Long productId, Long fileRecordId) {
        requireAccessible(productId);
        return productFileGateway.presignDownload(requireFile(productId, fileRecordId).getFileId());
    }

    @Override
    public String download(Long productId, Long fileRecordId) {
        requireAccessible(productId);
        return productFileGateway.presignDownload(requireFile(productId, fileRecordId).getFileId());
    }

    private ProductFileVO toVO(PrdProductFile file) {
        ProductFileVO vo = new ProductFileVO();
        vo.setId(file.getId());
        vo.setProductId(file.getProductId());
        vo.setFileCode(file.getFileCode());
        vo.setFileName(file.getFileName());
        vo.setFileType(file.getFileType());
        vo.setAttachCode(file.getAttachCode());
        vo.setSourceType(file.getSourceType());
        vo.setFileId(file.getFileId());
        vo.setVersionNo(file.getVersionNo());
        vo.setRefFlag(file.getRefFlag());
        vo.setStatus(file.getStatus());
        vo.setRemark(file.getRemark());
        vo.setCreateTime(file.getCreateTime());
        vo.setUpdateTime(file.getUpdateTime());
        return vo;
    }

    private PrdProductFile requireFile(Long productId, Long fileRecordId) {
        PrdProductFile file = fileRecordId == null ? null : prdProductFileMapper.selectById(fileRecordId);
        if (file == null || !productId.equals(file.getProductId())) {
            throw new BizException(ErrorCode.PRODUCT_FILE_NOT_FOUND);
        }
        return file;
    }

    /**
     * 文件登记记录按文件编码分组，组内版本号倒序，首条即最新版本。
     */
    private Map<String, List<PrdProductFile>> loadFileVersions(Long productId) {
        Map<String, List<PrdProductFile>> versions = new LinkedHashMap<>();
        for (PrdProductFile file : prdProductFileMapper.selectList(Wrappers.<PrdProductFile>lambdaQuery()
                .eq(PrdProductFile::getProductId, productId)
                .orderByAsc(PrdProductFile::getFileCode)
                .orderByDesc(PrdProductFile::getVersionNo))) {
            versions.computeIfAbsent(file.getFileCode(), key -> new ArrayList<>()).add(file);
        }
        return versions;
    }

    /**
     * 审批单行：由提交审批时生成，清单内仅支持预览、下载、删除（R-032 引用后不可删除）。
     */
    private ProductFileCatalogItemVO approvalItem(String fileCode, String expectedFileName,
                                                  Map<String, List<PrdProductFile>> versions) {
        ProductFileCatalogItemVO item = newItem(fileCode, expectedFileName);
        item.setFileType(ProductFileType.APPROVAL.name());
        item.setRequiredFlag(1);
        item.setGenerableFlag(0);
        fillLatest(item, versions.get(fileCode));
        item.setCanDelete(canDelete(item));
        return item;
    }

    /**
     * 附件行：可生成性与上传性由附件类型配置与发行信息完整性共同判定（R-026）。
     */
    private ProductFileCatalogItemVO attachmentItem(PrdProduct product, PrdAttachType attachType,
                                                    boolean issueComplete,
                                                    Map<String, List<PrdProductFile>> versions) {
        String fileCode = ProductConstants.FILE_CODE_ATTACHMENT + product.getId() + "_" + attachType.getAttachCode();
        ProductFileCatalogItemVO item = newItem(fileCode,
                product.getProdName() + "-" + attachType.getAttachName() + ".txt");
        item.setFileType(ProductFileType.ATTACHMENT.name());
        item.setAttachCode(attachType.getAttachCode());
        item.setAttachName(attachType.getAttachName());
        item.setRequiredFlag(attachType.getRequiredFlag());
        item.setGenerableFlag(attachType.getGenerableFlag());
        fillLatest(item, versions.get(fileCode));
        boolean generable = Integer.valueOf(1).equals(attachType.getGenerableFlag());
        boolean hasFile = item.getFileRecordId() != null;
        item.setCanGenerate(generable && issueComplete);
        item.setCanUpload(issueComplete);
        item.setCanRegenerate(generable && hasFile && issueComplete);
        item.setCanDelete(canDelete(item));
        if (!issueComplete) {
            item.setBlockedReason(ISSUE_INCOMPLETE_REASON);
        }
        return item;
    }

    private ProductFileCatalogItemVO newItem(String fileCode, String expectedFileName) {
        ProductFileCatalogItemVO item = new ProductFileCatalogItemVO();
        item.setRowKey(fileCode);
        item.setFileCode(fileCode);
        item.setFileName(expectedFileName);
        item.setStatus(ProductFileCatalogStatus.NOT_GENERATED.name());
        item.setVersionNo(0);
        item.setVersionCount(0);
        item.setRefFlag(0);
        return item;
    }

    /**
     * 当前版本回填：取版本状态为当前版本（ENABLED）的最新记录，没有记录即保持未生成。
     */
    private void fillLatest(ProductFileCatalogItemVO item, List<PrdProductFile> versions) {
        if (versions == null || versions.isEmpty()) {
            return;
        }
        item.setVersionCount(versions.size());
        PrdProductFile latest = null;
        for (PrdProductFile file : versions) {
            if (ProductFileStatus.ENABLED.name().equals(file.getStatus())) {
                latest = file;
                break;
            }
        }
        if (latest == null) {
            return;
        }
        item.setStatus(AttachmentSource.UPLOADED.name().equals(latest.getSourceType())
                ? ProductFileCatalogStatus.UPLOADED.name() : ProductFileCatalogStatus.GENERATED.name());
        item.setSourceType(latest.getSourceType());
        item.setFileRecordId(latest.getId());
        item.setFileId(latest.getFileId());
        item.setFileName(latest.getFileName());
        item.setVersionNo(latest.getVersionNo());
        item.setRefFlag(latest.getRefFlag());
        item.setUpdateTime(latest.getUpdateTime());
        item.setCanPreview(true);
        item.setCanDownload(true);
    }

    /**
     * 删除可行性：存在当前版本且未被审批引用，被引用文件不可删除（R-032）。
     */
    private boolean canDelete(ProductFileCatalogItemVO item) {
        return item.getFileRecordId() != null && !Integer.valueOf(1).equals(item.getRefFlag());
    }

    /**
     * 附件类型清单：启用中并按排序号升序，与发行信息补充页保持一致。
     */
    private List<PrdAttachType> listAttachTypes(Long prodTypeId) {
        return prdAttachTypeMapper.selectList(Wrappers.<PrdAttachType>lambdaQuery()
                .eq(PrdAttachType::getProdTypeId, prodTypeId)
                .eq(PrdAttachType::getStatus, EnableStatus.ENABLED.name())
                .orderByAsc(PrdAttachType::getSortNo)
                .orderByAsc(PrdAttachType::getId));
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
