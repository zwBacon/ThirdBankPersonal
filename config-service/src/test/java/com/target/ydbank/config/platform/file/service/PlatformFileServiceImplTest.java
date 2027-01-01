package com.target.ydbank.config.platform.file.service;

import com.target.ydbank.config.platform.file.config.MinioConfig.MinioProperties;
import com.target.ydbank.config.platform.file.dto.FileCommitDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignUploadDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignVO;
import com.target.ydbank.config.platform.file.dto.FileUploadDTO;
import com.target.ydbank.config.platform.file.dto.FileVO;
import com.target.ydbank.config.platform.file.entity.PltFile;
import com.target.ydbank.config.platform.file.entity.PltFileVersion;
import com.target.ydbank.config.platform.file.mapper.PltFileBizMapper;
import com.target.ydbank.config.platform.file.mapper.PltFileMapper;
import com.target.ydbank.config.platform.file.mapper.PltFileVersionMapper;
import com.target.ydbank.config.platform.service.PlatformParamService;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.ObjectWriteResponse;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文件管理单元测试，覆盖 R-031（文件只写 MinIO、桶与上限取参数）与
 * R-032（同名文件生成新版本、不覆盖历史版本）。
 */
@ExtendWith(MockitoExtension.class)
class PlatformFileServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-file-001";

    private static final String MODULE = "PRODUCT";

    private static final String BUCKET = "ydbank-file";

    private static final Long FILE_ID = 6001L;

    @Mock
    private PltFileMapper pltFileMapper;

    @Mock
    private PltFileVersionMapper pltFileVersionMapper;

    @Mock
    private PltFileBizMapper pltFileBizMapper;

    @Mock
    private PlatformParamService platformParamService;

    @Mock
    private MinioClient minioClient;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private PlatformFileServiceImpl fileService;

    @BeforeEach
    void setUp() throws Exception {
        MinioProperties properties = new MinioProperties();
        properties.setPresignedExpirySeconds(600);
        fileService = new PlatformFileServiceImpl(pltFileMapper, pltFileVersionMapper, pltFileBizMapper,
                platformParamService, minioClient, properties, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(platformParamService.getValue("file.storage.bucket")).thenReturn(BUCKET);
        lenient().when(platformParamService.getValue("file.path.prefix")).thenReturn("/file");
        lenient().when(platformParamService.getValue("file.max.size.mb")).thenReturn("50");
        lenient().when(platformParamService.getValue("file.preview.enabled")).thenReturn("TRUE");
        lenient().when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        ModuleContext.set(MODULE);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
    }

    // ==================== R-031 ====================

    @Test
    @DisplayName("R-031 上传：文件写入参数指定的 MinIO 桶，路径按模块/业务归属")
    void uploadShouldWriteToMinioWithParamBucket() throws Exception {
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(mock(ObjectWriteResponse.class));

        fileService.upload(uploadMeta(null), multipart("report.pdf", 1024L), IDEMPOTENT_KEY);

        ArgumentCaptor<PutObjectArgs> putCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(putCaptor.capture());
        assertEquals(BUCKET, putCaptor.getValue().bucket(), "存储桶取自 plt_param");
        assertTrue(putCaptor.getValue().object().startsWith("file/PRODUCT/APPROVAL/BIZ-1/"),
                "对象路径按 前缀/模块/业务类型/业务ID 归属");
        assertTrue(putCaptor.getValue().object().contains("/v1_"), "首版路径带 v1");

        ArgumentCaptor<PltFile> fileCaptor = ArgumentCaptor.forClass(PltFile.class);
        verify(pltFileMapper).insert(fileCaptor.capture());
        assertEquals(BUCKET, fileCaptor.getValue().getStorageBucket());
        assertEquals(putCaptor.getValue().object(), fileCaptor.getValue().getStoragePath());
        assertEquals(1, fileCaptor.getValue().getCurrentVersion().intValue());
        assertEquals(MODULE, fileCaptor.getValue().getModuleCode());

        ArgumentCaptor<PltFileVersion> versionCaptor = ArgumentCaptor.forClass(PltFileVersion.class);
        verify(pltFileVersionMapper).insert(versionCaptor.capture());
        assertEquals(1, versionCaptor.getValue().getVersionNo().intValue());
        assertEquals(BUCKET, versionCaptor.getValue().getStorageBucket());
    }

    @Test
    @DisplayName("R-031 上传：超过参数上限的文件被拒绝，不写入对象存储")
    void uploadShouldRejectOversizeFile() throws Exception {
        when(platformParamService.getValue("file.max.size.mb")).thenReturn("1");

        BizException exception = assertThrows(BizException.class,
                () -> fileService.upload(uploadMeta(null), multipart("big.zip", 2L * 1024 * 1024), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.FILE_TOO_LARGE.getCode(), exception.getCode());
        verify(minioClient, never()).putObject(any(PutObjectArgs.class));
        verify(pltFileMapper, never()).insert(any(PltFile.class));
    }

    @Test
    @DisplayName("R-031 删除：被业务引用的文件不可删除")
    void deleteShouldRejectReferencedFile() throws Exception {
        when(pltFileMapper.selectById(FILE_ID)).thenReturn(file(1, "file/PRODUCT/APPROVAL/BIZ-1/6001/v1_a.pdf"));
        when(pltFileBizMapper.countReferences(FILE_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> fileService.delete(FILE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.FILE_REFERENCED.getCode(), exception.getCode());
        verify(pltFileMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("R-031 删除：未被引用时逻辑删除，版本记录保留")
    void deleteShouldLogicDeleteWhenNotReferenced() throws Exception {
        when(pltFileMapper.selectById(FILE_ID)).thenReturn(file(1, "file/p"));
        when(pltFileBizMapper.countReferences(FILE_ID)).thenReturn(0L);
        when(pltFileMapper.deleteById(FILE_ID)).thenReturn(1);

        fileService.delete(FILE_ID, IDEMPOTENT_KEY);

        verify(pltFileMapper).deleteById(FILE_ID);
        verify(pltFileVersionMapper, never()).deleteById(any(Long.class));
    }

    // ==================== R-032 ====================

    @Test
    @DisplayName("R-032 同名文件再次上传：版本号递增，新版本路径不同且历史版本不覆盖")
    void uploadSameFileCodeShouldCreateNewVersion() throws Exception {
        PltFile existing = file(1, "file/PRODUCT/APPROVAL/BIZ-1/6001/v1_report.pdf");
        String previousPath = existing.getStoragePath();
        when(pltFileMapper.selectByFileCode(MODULE, "F-REPORT")).thenReturn(existing);
        when(pltFileMapper.casUpdateVersion(eq(FILE_ID), eq(1), eq(2), anyString(), any(), any(), any(), any(),
                anyString(), any())).thenReturn(1);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(mock(ObjectWriteResponse.class));

        fileService.upload(uploadMeta("F-REPORT"), multipart("report.pdf", 2048L), IDEMPOTENT_KEY);

        ArgumentCaptor<PutObjectArgs> putCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(putCaptor.capture());
        assertTrue(putCaptor.getValue().object().contains("/v2_"), "新版本路径带 v2");
        assertNotEquals(previousPath, putCaptor.getValue().object(), "历史版本对象不被覆盖");

        ArgumentCaptor<PltFileVersion> versionCaptor = ArgumentCaptor.forClass(PltFileVersion.class);
        verify(pltFileVersionMapper).insert(versionCaptor.capture());
        assertEquals(2, versionCaptor.getValue().getVersionNo().intValue());
        assertEquals(FILE_ID, versionCaptor.getValue().getFileId());

        // 版本递增走条件更新，不整行覆盖文件记录
        verify(pltFileMapper).casUpdateVersion(eq(FILE_ID), eq(1), eq(2), eq("report.pdf"), eq("pdf"),
                any(), eq(2048L), eq(BUCKET), eq(putCaptor.getValue().object()), any());
        verify(pltFileMapper, never()).updateById(any(PltFile.class));
    }

    @Test
    @DisplayName("R-032 版本冲突：并发上传时返回乐观锁冲突且不登记版本")
    void uploadSameFileCodeShouldRejectOnVersionConflict() throws Exception {
        PltFile existing = file(1, "file/p");
        when(pltFileMapper.selectByFileCode(MODULE, "F-REPORT")).thenReturn(existing);
        when(pltFileMapper.casUpdateVersion(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(0);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(mock(ObjectWriteResponse.class));

        BizException exception = assertThrows(BizException.class,
                () -> fileService.upload(uploadMeta("F-REPORT"), multipart("report.pdf", 10L), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-035 直传登记：缺少幂等键时拒绝登记，不落文件与版本元信息")
    void commitShouldRejectMissingIdempotentKey() {
        FileCommitDTO dto = commitDto();

        BizException exception = assertThrows(BizException.class, () -> fileService.commit(dto, null));

        assertEquals(ErrorCode.PARAM_MISSING.getCode(), exception.getCode());
        verify(pltFileVersionMapper, never()).insert(any(PltFileVersion.class));
        verify(pltFileMapper, never()).insert(any(PltFile.class));
    }

    @Test
    @DisplayName("R-035 直传登记：携带幂等键时按登记业务类型抢占键位后才登记")
    void commitShouldAcquireIdempotentKeyBeforeRegister() {
        fileService.commit(commitDto(), IDEMPOTENT_KEY);

        verify(valueOperations).setIfAbsent(eq("ydbank:idempotent:PLATFORM_FILE_COMMIT:" + IDEMPOTENT_KEY),
                eq("1"), any(Duration.class));
        verify(pltFileVersionMapper).insert(any(PltFileVersion.class));
    }

    @Test
    @DisplayName("R-032 直传登记：只登记元信息，不再上传文件内容")
    void commitShouldRegisterMetadataOnly() throws Exception {
        FileCommitDTO dto = commitDto();

        FileVO vo = fileService.commit(dto, IDEMPOTENT_KEY);

        assertNotNull(vo);
        verify(minioClient, never()).putObject(any(PutObjectArgs.class));
        ArgumentCaptor<PltFileVersion> versionCaptor = ArgumentCaptor.forClass(PltFileVersion.class);
        verify(pltFileVersionMapper).insert(versionCaptor.capture());
        assertEquals(1, versionCaptor.getValue().getVersionNo().intValue());
        assertEquals(dto.getStoragePath(), versionCaptor.getValue().getStoragePath());
    }

    private FileCommitDTO commitDto() {
        FileCommitDTO dto = new FileCommitDTO();
        dto.setFileName("contract.pdf");
        dto.setStorageBucket(BUCKET);
        dto.setStoragePath("file/PRODUCT/APPROVAL/BIZ-1/7001/v1_contract.pdf");
        dto.setSizeBytes(4096L);
        dto.setMimeType("application/pdf");
        dto.setBizType("APPROVAL");
        dto.setBizId("BIZ-1");
        return dto;
    }

    @Test
    @DisplayName("预签名：返回对象存储地址，不经过服务内存")
    void presignUploadShouldReturnMinioUrl() throws Exception {
        when(minioClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("http://minio:9000/ydbank-file/file/x?signature=abc");

        FilePresignUploadDTO dto = new FilePresignUploadDTO();
        dto.setFileName("big.zip");
        dto.setBizType("APPROVAL");
        dto.setBizId("BIZ-1");

        FilePresignVO vo = fileService.presignUpload(dto);

        assertEquals(BUCKET, vo.getBucket());
        assertTrue(vo.getObjectName().startsWith("file/PRODUCT/APPROVAL/BIZ-1/"));
        assertTrue(vo.getUrl().startsWith("http://minio:9000/"));
        assertEquals(600, vo.getExpireSeconds().intValue());
    }

    @Test
    @DisplayName("预览：参数关闭时仅可下载")
    void previewShouldRespectParamSwitch() throws Exception {
        when(platformParamService.getValue("file.preview.enabled")).thenReturn("FALSE");
        when(pltFileMapper.selectById(FILE_ID)).thenReturn(file(1, "file/p"));

        BizException exception = assertThrows(BizException.class, () -> fileService.preview(FILE_ID));

        assertEquals(ErrorCode.FILE_PREVIEW_DISABLED.getCode(), exception.getCode());
    }

    private FileUploadDTO uploadMeta(String fileCode) {
        FileUploadDTO meta = new FileUploadDTO();
        meta.setFileCode(fileCode);
        meta.setBizType("APPROVAL");
        meta.setBizId("BIZ-1");
        meta.setBizNo("AP-0001");
        meta.setCategory("CONTRACT");
        return meta;
    }

    private MultipartFile multipart(String fileName, long size) throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        org.mockito.Mockito.lenient().when(file.isEmpty()).thenReturn(false);
        org.mockito.Mockito.lenient().when(file.getSize()).thenReturn(size);
        org.mockito.Mockito.lenient().when(file.getOriginalFilename()).thenReturn(fileName);
        org.mockito.Mockito.lenient().when(file.getContentType()).thenReturn("application/pdf");
        org.mockito.Mockito.lenient().when(file.getInputStream()).thenAnswer(invocation ->
                new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8)));
        return file;
    }

    private PltFile file(int currentVersion, String storagePath) {
        PltFile file = new PltFile();
        file.setId(FILE_ID);
        file.setModuleCode(MODULE);
        file.setFileCode("F-REPORT");
        file.setFileName("report.pdf");
        file.setFileType("UPLOADED");
        file.setFileSuffix("pdf");
        file.setMimeType("application/pdf");
        file.setSizeBytes(1024L);
        file.setStorageBucket(BUCKET);
        file.setStoragePath(storagePath);
        file.setCurrentVersion(currentVersion);
        file.setStatus("ENABLED");
        file.setVersion(0);
        file.setDelFlag(0);
        return file;
    }
}
