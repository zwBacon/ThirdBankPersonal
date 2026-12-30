package com.target.ydbank.config.platform.file.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import com.target.ydbank.config.platform.file.service.PlatformFileService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文件管理接口。
 * <p>
 * 依据《平台能力》9.6、R-031、R-032：上传流式写入 MinIO，下载以流回传，大文件走预签名直传；
 * 同名文件生成新版本，不覆盖历史版本。
 */
@RestController
@RequestMapping("/config/platform/file")
@Validated
public class PlatformFileController {

    /** 所属页面菜单编码：文件柜 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_FILE";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final PlatformFileService platformFileService;

    public PlatformFileController(PlatformFileService platformFileService) {
        this.platformFileService = platformFileService;
    }

    /**
     * 上传文件：流式写入对象存储，相同文件编码生成新版本。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_UPLOAD", name = "文件上传", type = PermissionType.FILE, page = PAGE_CODE)
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<FileVO> upload(@Valid FileUploadDTO meta, @RequestPart("file") MultipartFile file,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        return Result.ok(platformFileService.upload(meta, file, idempotentKey));
    }

    /**
     * 下载文件：以流方式回传，可指定历史版本。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_DOWNLOAD", name = "文件下载", type = PermissionType.FILE,
            page = PAGE_CODE)
    @GetMapping("/{fileId}/download")
    public ResponseEntity<StreamingResponseBody> download(
            @PathVariable("fileId") Long fileId,
            @RequestParam(value = "versionNo", required = false) Integer versionNo) {
        FileContent content = platformFileService.download(fileId, versionNo);
        StreamingResponseBody body = outputStream -> {
            try (InputStream inputStream = content.inputStream()) {
                inputStream.transferTo(outputStream);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mimeType() == null
                        ? MediaType.APPLICATION_OCTET_STREAM_VALUE : content.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(content.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(body);
    }

    /**
     * 预览文件：受参数 file.preview.enabled 控制，返回预签名地址。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_PREVIEW", name = "文件预览", type = PermissionType.FILE,
            page = PAGE_CODE)
    @GetMapping("/{fileId}/preview")
    public Result<FilePresignVO> preview(@PathVariable("fileId") Long fileId) {
        return Result.ok(platformFileService.preview(fileId));
    }

    /**
     * 删除文件：被业务引用时拒绝，删除为逻辑删除。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_DELETE", name = "文件删除", type = PermissionType.DELETE,
            page = PAGE_CODE)
    @DeleteMapping("/{fileId}")
    public Result<Void> delete(@PathVariable("fileId") Long fileId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        platformFileService.delete(fileId, idempotentKey);
        return Result.ok();
    }

    /**
     * 归类/分档。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_CLASSIFY", name = "文件归类分档", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/{fileId}/classify")
    public Result<Void> classify(@PathVariable("fileId") Long fileId,
                                 @Valid @RequestBody FileClassifyDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        platformFileService.classify(fileId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 绑定业务归属，绑定后文件不可删除。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_BIND", name = "文件业务绑定", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/{fileId}/bind-biz")
    public Result<Void> bindBiz(@PathVariable("fileId") Long fileId,
                                @Valid @RequestBody FileBizDTO dto,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        platformFileService.bindBiz(fileId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 查看文件全部版本。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_VERSIONS", name = "文件版本查看", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{fileId}/versions")
    public Result<List<FileVersionVO>> versions(@PathVariable("fileId") Long fileId) {
        return Result.ok(platformFileService.versions(fileId));
    }

    /**
     * 查询文件详情。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_QUERY", name = "文件详情查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{fileId}")
    public Result<FileVO> get(@PathVariable("fileId") Long fileId) {
        return Result.ok(platformFileService.get(fileId));
    }

    /**
     * 分页查询文件。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_LIST", name = "文件列表查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping
    public Result<Page<FileVO>> page(@Valid FileQueryDTO query) {
        return Result.ok(platformFileService.page(query));
    }

    /**
     * 生成预签名上传地址，大文件由调用方直传对象存储。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_PRESIGN_UPLOAD", name = "文件预签名上传", type = PermissionType.FILE,
            page = PAGE_CODE)
    @PostMapping("/presign-upload")
    public Result<FilePresignVO> presignUpload(@Valid @RequestBody FilePresignUploadDTO dto) {
        return Result.ok(platformFileService.presignUpload(dto));
    }

    /**
     * 直传完成后登记文件元信息。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_COMMIT", name = "文件元信息登记", type = PermissionType.FILE,
            page = PAGE_CODE)
    @PostMapping("/commit")
    public Result<FileVO> commit(@Valid @RequestBody FileCommitDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        return Result.ok(platformFileService.commit(dto, idempotentKey));
    }

    /**
     * 生成预签名下载地址。
     */
    @Permission(code = "CONFIG_PLATFORM_FILE_PRESIGN_DOWNLOAD", name = "文件预签名下载", type = PermissionType.FILE,
            page = PAGE_CODE)
    @GetMapping("/{fileId}/presign-download")
    public Result<String> presignDownload(@PathVariable("fileId") Long fileId) {
        return Result.ok(platformFileService.presignDownload(fileId));
    }
}
