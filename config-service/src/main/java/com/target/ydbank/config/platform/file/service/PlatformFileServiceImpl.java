package com.target.ydbank.config.platform.file.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.platform.file.config.MinioConfig.MinioProperties;
import com.target.ydbank.config.platform.file.dto.FileBizDTO;
import com.target.ydbank.config.platform.file.dto.FileClassifyDTO;
import com.target.ydbank.config.platform.file.dto.FileCommitDTO;
import com.target.ydbank.config.platform.file.dto.FileContent;
import com.target.ydbank.config.platform.file.dto.FilePresignUploadDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignVO;
import com.target.ydbank.config.platform.file.dto.FileQueryDTO;
import com.target.ydbank.config.platform.file.dto.FileUploadDTO;
import com.target.ydbank.config.platform.file.dto.FileVO;
import com.target.ydbank.config.platform.file.dto.FileVersionVO;
import com.target.ydbank.config.platform.file.entity.PltFile;
import com.target.ydbank.config.platform.file.entity.PltFileBiz;
import com.target.ydbank.config.platform.file.entity.PltFileVersion;
import com.target.ydbank.config.platform.file.mapper.PltFileBizMapper;
import com.target.ydbank.config.platform.file.mapper.PltFileMapper;
import com.target.ydbank.config.platform.file.mapper.PltFileVersionMapper;
import com.target.ydbank.config.platform.service.PlatformParamService;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.ObjectWriteResponse;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 文件管理实现。
 * <p>
 * R-031：所有文件只写入 MinIO，服务进程不落地本地磁盘；上传以流方式传输。
 * R-032：相同 fileCode 的上传生成新版本，每个版本独立对象路径，历史版本不覆盖。
 * 单文件大小上限与存储桶、路径前缀均按模块从 plt_param 读取。
 */
@Service
@Slf4j
public class PlatformFileServiceImpl implements PlatformFileService {

    /** 存储桶参数键 */
    private static final String PARAM_BUCKET = "file.storage.bucket";

    /** 路径前缀参数键 */
    private static final String PARAM_PATH_PREFIX = "file.path.prefix";

    /** 单文件大小上限参数键（MB） */
    private static final String PARAM_MAX_SIZE_MB = "file.max.size.mb";

    /** 在线预览开关参数键 */
    private static final String PARAM_PREVIEW_ENABLED = "file.preview.enabled";

    /** 默认存储桶 */
    private static final String DEFAULT_BUCKET = "ydbank-file";

    /** 默认路径前缀 */
    private static final String DEFAULT_PATH_PREFIX = "/file";

    /** 默认单文件大小上限（MB） */
    private static final long DEFAULT_MAX_SIZE_MB = 50L;

    /** 上传幂等业务类型 */
    private static final String BIZ_TYPE_UPLOAD = "PLATFORM_FILE_UPLOAD";

    /** 元信息登记幂等业务类型 */
    private static final String BIZ_TYPE_COMMIT = "PLATFORM_FILE_COMMIT";

    /** 删除幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PLATFORM_FILE_DELETE";

    /** 归类幂等业务类型 */
    private static final String BIZ_TYPE_CLASSIFY = "PLATFORM_FILE_CLASSIFY";

    /** 业务绑定幂等业务类型 */
    private static final String BIZ_TYPE_BIND = "PLATFORM_FILE_BIND";

    /** 字节换算：1MB */
    private static final long MB = 1024L * 1024L;

    /** 预签名上传路径中的临时目录 */
    private static final String INCOMING_DIR = "incoming";

    private final PltFileMapper pltFileMapper;

    private final PltFileVersionMapper pltFileVersionMapper;

    private final PltFileBizMapper pltFileBizMapper;

    private final PlatformParamService platformParamService;

    private final MinioClient minioClient;

    private final MinioProperties minioProperties;

    private final StringRedisTemplate redisTemplate;

    public PlatformFileServiceImpl(PltFileMapper pltFileMapper, PltFileVersionMapper pltFileVersionMapper,
                                   PltFileBizMapper pltFileBizMapper, PlatformParamService platformParamService,
                                   MinioClient minioClient, MinioProperties minioProperties,
                                   StringRedisTemplate redisTemplate) {
        this.pltFileMapper = pltFileMapper;
        this.pltFileVersionMapper = pltFileVersionMapper;
        this.pltFileBizMapper = pltFileBizMapper;
        this.platformParamService = platformParamService;
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileVO upload(FileUploadDTO meta, MultipartFile file, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_UPLOAD, idempotentKey, () -> {
            if (file == null || file.isEmpty()) {
                log.info("upload file is empty");
                throw new BizException(ErrorCode.PARAM_MISSING);
            }
            assertSizeAllowed(file.getSize());
            String module = ModuleScope.current();
            String bucket = storageBucket();
            String fileName = Objects.requireNonNullElse(file.getOriginalFilename(), "unnamed");
            PltFile existing = findExisting(meta.getFileCode());
            long fileId = existing == null ? IdWorker.getId() : existing.getId();
            int nextVersion = existing == null ? 1 : existing.getCurrentVersion() + 1;
            String objectName = buildObjectName(module, meta.getBizType(), meta.getBizId(), fileId, nextVersion,
                    fileName);
            putObject(bucket, objectName, file);
            return register(module, existing, fileId, nextVersion, fileName, bucket, objectName, file.getSize(),
                    file.getContentType(), meta.getFileType(), meta.getBizType(), meta.getBizId(), meta.getBizNo(),
                    meta.getCategory(), meta.getRemark(), null, meta.getFileCode());
        });
    }

    @Override
    public FileContent download(Long fileId, Integer versionNo) {
        PltFile file = requireFile(fileId);
        PltFileVersion version = versionNo == null
                ? pltFileVersionMapper.selectByVersion(fileId, file.getCurrentVersion())
                : pltFileVersionMapper.selectByVersion(fileId, versionNo);
        String bucket = version == null ? file.getStorageBucket() : version.getStorageBucket();
        String objectName = version == null ? file.getStoragePath() : version.getStoragePath();
        String fileName = version == null ? file.getFileName() : version.getFileName();
        try {
            InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket).object(objectName).build());
            return new FileContent(fileName, file.getMimeType(), file.getSizeBytes(), stream);
        } catch (Exception ex) {
            throw new BizException(ErrorCode.FILE_STORAGE_ERROR, ex);
        }
    }

    @Override
    public FilePresignVO preview(Long fileId) {
        PltFile file = requireFile(fileId);
        if (!previewEnabled()) {
            throw new BizException(ErrorCode.FILE_PREVIEW_DISABLED);
        }
        return presign(Method.GET, file.getStorageBucket(), file.getStoragePath());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long fileId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            requireFile(fileId);
            if (pltFileBizMapper.countReferences(fileId) > 0) {
                throw new BizException(ErrorCode.FILE_REFERENCED);
            }
            // 逻辑删除：历史版本记录保留，便于审计追溯（R-032）
            if (pltFileMapper.deleteById(fileId) == 0) {
                throw new BizException(ErrorCode.FILE_NOT_FOUND);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void classify(Long fileId, FileClassifyDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_CLASSIFY, idempotentKey, () -> {
            PltFile existing = requireFile(fileId);
            existing.setCategory(dto.getCategory());
            existing.setRemark(dto.getRemark());
            if (pltFileMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindBiz(Long fileId, FileBizDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_BIND, idempotentKey, () -> {
            requireFile(fileId);
            PltFileBiz biz = new PltFileBiz();
            biz.setModuleCode(ModuleScope.current());
            biz.setFileId(fileId);
            biz.setBizType(dto.getBizType());
            biz.setBizId(dto.getBizId());
            biz.setBizNo(dto.getBizNo());
            biz.setRefFlag(1);
            biz.setRemark(dto.getRemark());
            pltFileBizMapper.insert(biz);
            return null;
        });
    }

    @Override
    public List<FileVersionVO> versions(Long fileId) {
        requireFile(fileId);
        return pltFileVersionMapper.selectByFileId(fileId).stream().map(this::toVersionVO).toList();
    }

    @Override
    public FileVO get(Long fileId) {
        return toVO(requireFile(fileId));
    }

    @Override
    public Page<FileVO> page(FileQueryDTO query) {
        Page<PltFile> page = pltFileMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<PltFile>lambdaQuery()
                        .like(StringUtils.hasText(query.getFileName()), PltFile::getFileName, query.getFileName())
                        .eq(StringUtils.hasText(query.getFileCode()), PltFile::getFileCode, query.getFileCode())
                        .eq(StringUtils.hasText(query.getFileType()), PltFile::getFileType, query.getFileType())
                        .eq(StringUtils.hasText(query.getCategory()), PltFile::getCategory, query.getCategory())
                        .orderByDesc(PltFile::getId));
        Page<FileVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return result;
    }

    @Override
    public FilePresignVO presignUpload(FilePresignUploadDTO dto) {
        String module = ModuleScope.current();
        String bucket = storageBucket();
        String objectName = buildObjectName(module, dto.getBizType(), dto.getBizId(), IdWorker.getId(), 1,
                dto.getFileName());
        ensureBucket(bucket);
        String url = presignUrl(Method.PUT, bucket, objectName);
        FilePresignVO vo = new FilePresignVO();
        vo.setBucket(bucket);
        vo.setObjectName(objectName);
        vo.setUrl(url);
        vo.setExpireSeconds(expirySeconds());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileVO commit(FileCommitDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_COMMIT, idempotentKey, () -> {
            assertSizeAllowed(dto.getSizeBytes() == null ? 0L : dto.getSizeBytes());
            String module = ModuleScope.current();
            PltFile existing = findExisting(dto.getFileCode());
            long fileId = existing == null ? IdWorker.getId() : existing.getId();
            int nextVersion = existing == null ? 1 : existing.getCurrentVersion() + 1;
            return register(module, existing, fileId, nextVersion, dto.getFileName(), dto.getStorageBucket(),
                    dto.getStoragePath(), dto.getSizeBytes(), dto.getMimeType(), dto.getFileType(),
                    dto.getBizType(), dto.getBizId(), dto.getBizNo(), dto.getCategory(), dto.getRemark(),
                    dto.getFileHash(), dto.getFileCode());
        });
    }

    @Override
    public String presignDownload(Long fileId) {
        PltFile file = requireFile(fileId);
        return presignUrl(Method.GET, file.getStorageBucket(), file.getStoragePath());
    }

    /**
     * 登记文件与版本元信息：新文件插入，同编码文件递增版本且历史版本保留（R-032）。
     */
    private FileVO register(String module, PltFile existing, long fileId, int versionNo, String fileName,
                            String bucket, String objectName, Long sizeBytes, String mimeType, String fileType,
                            String bizType, String bizId, String bizNo, String category, String remark,
                            String fileHash, String fileCode) {
        PltFileVersion version = new PltFileVersion();
        version.setModuleCode(module);
        version.setFileId(fileId);
        version.setVersionNo(versionNo);
        version.setFileName(fileName);
        version.setStorageBucket(bucket);
        version.setStoragePath(objectName);
        version.setSizeBytes(sizeBytes == null ? 0L : sizeBytes);
        version.setFileHash(fileHash);
        version.setRemark(remark);
        pltFileVersionMapper.insert(version);

        PltFile target;
        if (existing == null) {
            target = new PltFile();
            target.setId(fileId);
            target.setModuleCode(module);
            target.setFileCode(StringUtils.hasText(fileCode) ? fileCode : String.valueOf(fileId));
            target.setFileName(fileName);
            target.setFileType(StringUtils.hasText(fileType) ? fileType : "UPLOADED");
            target.setFileSuffix(suffixOf(fileName));
            target.setMimeType(mimeType);
            target.setSizeBytes(version.getSizeBytes());
            target.setStorageBucket(bucket);
            target.setStoragePath(objectName);
            target.setCategory(category);
            target.setCurrentVersion(versionNo);
            target.setStatus("ENABLED");
            target.setRemark(remark);
            pltFileMapper.insert(target);
        } else {
            if (pltFileMapper.casUpdateVersion(fileId, existing.getCurrentVersion(), versionNo, fileName,
                    suffixOf(fileName), mimeType, version.getSizeBytes(), bucket, objectName,
                    UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            target = existing;
            target.setFileName(fileName);
            target.setFileSuffix(suffixOf(fileName));
            target.setMimeType(mimeType);
            target.setSizeBytes(version.getSizeBytes());
            target.setStorageBucket(bucket);
            target.setStoragePath(objectName);
            target.setCurrentVersion(versionNo);
        }
        if (StringUtils.hasText(bizType) && StringUtils.hasText(bizId)) {
            PltFileBiz biz = new PltFileBiz();
            biz.setModuleCode(module);
            biz.setFileId(fileId);
            biz.setBizType(bizType);
            biz.setBizId(bizId);
            biz.setBizNo(bizNo);
            biz.setRefFlag(1);
            pltFileBizMapper.insert(biz);
        }
        return toVO(target);
    }

    /**
     * 同名文件按 fileCode 归并版本；未传 fileCode 时视为新文件。
     */
    private PltFile findExisting(String fileCode) {
        if (!StringUtils.hasText(fileCode)) {
            return null;
        }
        return pltFileMapper.selectByFileCode(ModuleScope.current(), fileCode);
    }

    /**
     * 对象路径：前缀/模块/业务类型/业务ID/文件ID/v版本_文件名，各版本路径互不相同。
     */
    private String buildObjectName(String module, String bizType, String bizId, long fileId, int versionNo,
                                   String fileName) {
        String prefix = pathPrefix();
        String safeName = sanitize(fileName);
        return String.format("%s/%s/%s/%s/%d/v%d_%s", prefix, module,
                StringUtils.hasText(bizType) ? bizType : INCOMING_DIR,
                StringUtils.hasText(bizId) ? bizId : INCOMING_DIR, fileId, versionNo, safeName);
    }

    /**
     * 流式上传至对象存储：只经过内存缓冲区，不落本地磁盘（R-031）。
     */
    private void putObject(String bucket, String objectName, MultipartFile file) {
        ensureBucket(bucket);
        try (InputStream inputStream = file.getInputStream()) {
            ObjectWriteResponse response = minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(Objects.requireNonNullElse(file.getContentType(), "application/octet-stream"))
                    .build());
            if (response == null) {
                throw new BizException(ErrorCode.FILE_STORAGE_ERROR);
            }
        } catch (IOException | RuntimeException ex) {
            if (ex instanceof BizException bizException) {
                throw bizException;
            }
            throw new BizException(ErrorCode.FILE_STORAGE_ERROR, ex);
        } catch (Exception ex) {
            throw new BizException(ErrorCode.FILE_STORAGE_ERROR, ex);
        }
    }

    /**
     * 存储桶按模块参数创建：参数值优先，缺失时使用默认桶。
     */
    private void ensureBucket(String bucket) {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception ex) {
            throw new BizException(ErrorCode.FILE_STORAGE_ERROR, ex);
        }
    }

    private FilePresignVO presign(Method method, String bucket, String objectName) {
        FilePresignVO vo = new FilePresignVO();
        vo.setBucket(bucket);
        vo.setObjectName(objectName);
        vo.setUrl(presignUrl(method, bucket, objectName));
        vo.setExpireSeconds(expirySeconds());
        return vo;
    }

    private String presignUrl(Method method, String bucket, String objectName) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(method)
                    .bucket(bucket)
                    .object(objectName)
                    .expiry(expirySeconds(), TimeUnit.SECONDS)
                    .build());
        } catch (Exception ex) {
            throw new BizException(ErrorCode.FILE_STORAGE_ERROR, ex);
        }
    }

    /**
     * 单文件大小上限：按模块从 plt_param 读取，不在配置文件固化。
     */
    private void assertSizeAllowed(long sizeBytes) {
        long maxMb = DEFAULT_MAX_SIZE_MB;
        String configured = platformParamService.getValue(PARAM_MAX_SIZE_MB);
        if (StringUtils.hasText(configured)) {
            try {
                maxMb = new BigDecimal(configured.trim()).longValue();
            } catch (NumberFormatException ex) {
                maxMb = DEFAULT_MAX_SIZE_MB;
            }
        }
        if (sizeBytes > maxMb * MB) {
            throw new BizException(ErrorCode.FILE_TOO_LARGE);
        }
    }

    private boolean previewEnabled() {
        String value = platformParamService.getValue(PARAM_PREVIEW_ENABLED);
        return !StringUtils.hasText(value) || "TRUE".equalsIgnoreCase(value.trim())
                || "1".equals(value.trim());
    }

    private String storageBucket() {
        String bucket = platformParamService.getValue(PARAM_BUCKET);
        return StringUtils.hasText(bucket) ? bucket.trim() : DEFAULT_BUCKET;
    }

    private String pathPrefix() {
        String prefix = platformParamService.getValue(PARAM_PATH_PREFIX);
        String value = StringUtils.hasText(prefix) ? prefix.trim() : DEFAULT_PATH_PREFIX;
        return value.startsWith("/") ? value.substring(1) : value;
    }

    private int expirySeconds() {
        return minioProperties.getPresignedExpirySeconds() > 0
                ? minioProperties.getPresignedExpirySeconds() : 600;
    }

    private PltFile requireFile(Long fileId) {
        PltFile file = fileId == null ? null : pltFileMapper.selectById(fileId);
        if (file == null) {
            throw new BizException(ErrorCode.FILE_NOT_FOUND);
        }
        return file;
    }

    private String suffixOf(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return null;
        }
        int index = fileName.lastIndexOf('.');
        return index < 0 ? null : fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 去除路径分隔符，避免对象路径被文件名污染。
     */
    private String sanitize(String fileName) {
        String name = StringUtils.hasText(fileName) ? fileName.trim() : "unnamed";
        String cleaned = name.replace("\\", "_").replace("/", "_").replace("..", "_");
        return cleaned.length() > 128 ? cleaned.substring(cleaned.length() - 128) : cleaned;
    }

    private FileVO toVO(PltFile file) {
        FileVO vo = new FileVO();
        vo.setId(file.getId());
        vo.setModuleCode(file.getModuleCode());
        vo.setFileCode(file.getFileCode());
        vo.setFileName(file.getFileName());
        vo.setFileType(file.getFileType());
        vo.setFileSuffix(file.getFileSuffix());
        vo.setMimeType(file.getMimeType());
        vo.setSizeBytes(file.getSizeBytes());
        vo.setStorageBucket(file.getStorageBucket());
        vo.setStoragePath(file.getStoragePath());
        vo.setCategory(file.getCategory());
        vo.setCurrentVersion(file.getCurrentVersion());
        vo.setStatus(file.getStatus());
        vo.setRemark(file.getRemark());
        vo.setCreateTime(file.getCreateTime());
        return vo;
    }

    private FileVersionVO toVersionVO(PltFileVersion version) {
        FileVersionVO vo = new FileVersionVO();
        vo.setId(version.getId());
        vo.setVersionNo(version.getVersionNo());
        vo.setFileName(version.getFileName());
        vo.setStorageBucket(version.getStorageBucket());
        vo.setStoragePath(version.getStoragePath());
        vo.setSizeBytes(version.getSizeBytes());
        vo.setFileHash(version.getFileHash());
        vo.setRemark(version.getRemark());
        vo.setCreateTime(version.getCreateTime());
        return vo;
    }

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
