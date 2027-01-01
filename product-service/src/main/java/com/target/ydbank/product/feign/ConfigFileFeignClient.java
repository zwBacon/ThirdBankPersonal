package com.target.ydbank.product.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.feign.dto.RemoteFileCommitDTO;
import com.target.ydbank.product.feign.dto.RemoteFilePresignUploadDTO;
import com.target.ydbank.product.feign.dto.RemoteFilePresignVO;
import com.target.ydbank.product.feign.dto.RemoteFileVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * 配置中心文件契约客户端（路径对齐 {@code ConfigFileFeignApi}）。
 * <p>
 * 依据 R-031：服务间不整包传输文件内容——上传走预签名 PUT 地址直传对象存储，
 * 服务只登记与查询元信息。
 */
@FeignClient(name = "config-service", contextId = "productConfigFileFeignClient",
        path = "/config/internal/file")
public interface ConfigFileFeignClient {

    /**
     * 申请预签名上传地址，调用方凭 URL 直传对象存储。
     */
    @PostMapping("/presign-upload")
    Result<RemoteFilePresignVO> presignUpload(@RequestBody RemoteFilePresignUploadDTO dto);

    /**
     * 直传完成后登记文件元信息，相同文件编码生成新版本（R-032）。
     * <p>
     * 写操作必须携带幂等键（R-035）：由文件网关按登记单元派生后经 {@code Idempotent-Key} 透传，
     * 服务间调用不得省略该请求头。
     */
    @PostMapping("/commit")
    Result<RemoteFileVO> commit(@RequestBody RemoteFileCommitDTO dto,
                                @RequestHeader("Idempotent-Key") String idempotentKey);

    /**
     * 申请预签名下载地址，前端凭 URL 直取对象存储（R-031）。
     */
    @GetMapping("/{fileId}/presign-download")
    Result<String> presignDownload(@PathVariable("fileId") Long fileId);
}
