package com.target.ydbank.config.platform.file.controller;

import com.target.ydbank.config.feign.ConfigFileFeignApi;
import com.target.ydbank.config.platform.file.dto.FileCommitDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignUploadDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignVO;
import com.target.ydbank.config.platform.file.dto.FileVO;
import com.target.ydbank.config.platform.file.service.PlatformFileService;
import com.target.ydbank.iam.core.Result;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件契约实现（服务间内部接口，挂载 /config/internal 前缀）。
 * <p>
 * 只提供元信息与预签名地址，服务间不传输文件内容本体，避免大文件整包进内存（R-031）。
 */
@RestController
public class ConfigFileInternalController implements ConfigFileFeignApi {

    private final PlatformFileService platformFileService;

    public ConfigFileInternalController(PlatformFileService platformFileService) {
        this.platformFileService = platformFileService;
    }

    @Override
    public Result<FileVO> getFile(Long fileId) {
        return Result.ok(platformFileService.get(fileId));
    }

    @Override
    public Result<FilePresignVO> presignUpload(FilePresignUploadDTO dto) {
        return Result.ok(platformFileService.presignUpload(dto));
    }

    @Override
    public Result<FileVO> commit(FileCommitDTO dto, String idempotentKey) {
        // 幂等键由调用方透传，服务端校验不放宽（R-035）
        return Result.ok(platformFileService.commit(dto, idempotentKey));
    }

    @Override
    public Result<String> presignDownload(Long fileId) {
        return Result.ok(platformFileService.presignDownload(fileId));
    }
}
