package com.target.ydbank.config.feign;

import com.target.ydbank.config.platform.file.dto.FileCommitDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignUploadDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignVO;
import com.target.ydbank.config.platform.file.dto.FileVO;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 配置中心提供给其他服务的文件契约（服务间内部接口，禁止经网关对外开放）。
 * <p>
 * 依据《平台能力》9.6、R-031：服务间不整包传输文件内容——
 * 上传走预签名 PUT 地址直传，下载走预签名 GET 地址，服务只登记与查询元信息。
 */
@RequestMapping("/config/internal/file")
public interface ConfigFileFeignApi {

    /**
     * 查询文件元信息。
     *
     * @return 文件不存在时返回 code=31004
     */
    @GetMapping("/{fileId}")
    Result<FileVO> getFile(@PathVariable("fileId") Long fileId);

    /**
     * 申请预签名上传地址，调用方凭 URL 直传对象存储。
     */
    @PostMapping("/presign-upload")
    Result<FilePresignVO> presignUpload(@Valid @RequestBody FilePresignUploadDTO dto);

    /**
     * 直传完成后登记文件元信息，相同文件编码生成新版本（R-032）。
     */
    @PostMapping("/commit")
    Result<FileVO> commit(@Valid @RequestBody FileCommitDTO dto);

    /**
     * 申请预签名下载地址，避免整包读入内存。
     */
    @GetMapping("/{fileId}/presign-download")
    Result<String> presignDownload(@PathVariable("fileId") Long fileId);
}
