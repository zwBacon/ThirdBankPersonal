package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.ProductFileQueryDTO;
import com.target.ydbank.product.dto.ProductFileVO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductFile;
import com.target.ydbank.product.enums.ProductFileStatus;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductFileMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.function.Supplier;

/**
 * 产品文件管理实现。
 * <p>
 * 生成与上传直接复用发行信息补充的批次机制（R-028），本服务负责文件视图、删除、
 * 重新生成与预览下载；依据 R-032，同名文件生成新版本、被审批引用的文件不可删除。
 */
@Service
public class ProductFileServiceImpl implements ProductFileService {

    /** 删除文件幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PRODUCT_FILE_DELETE";

    /** 重新生成幂等业务类型 */
    private static final String BIZ_TYPE_REGENERATE = "PRODUCT_FILE_REGENERATE";

    private final PrdProductMapper prdProductMapper;

    private final PrdProductFileMapper prdProductFileMapper;

    private final PrdGenDetailMapper prdGenDetailMapper;

    private final ProductFileGateway productFileGateway;

    private final IssueInfoService issueInfoService;

    private final StringRedisTemplate redisTemplate;

    public ProductFileServiceImpl(PrdProductMapper prdProductMapper, PrdProductFileMapper prdProductFileMapper,
                                  PrdGenDetailMapper prdGenDetailMapper, ProductFileGateway productFileGateway,
                                  IssueInfoService issueInfoService, StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductFileMapper = prdProductFileMapper;
        this.prdGenDetailMapper = prdGenDetailMapper;
        this.productFileGateway = productFileGateway;
        this.issueInfoService = issueInfoService;
        this.redisTemplate = redisTemplate;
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
