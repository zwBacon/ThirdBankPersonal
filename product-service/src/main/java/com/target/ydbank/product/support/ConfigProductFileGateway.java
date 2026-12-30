package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.feign.ConfigFileFeignClient;
import com.target.ydbank.product.feign.dto.RemoteFileCommitDTO;
import com.target.ydbank.product.feign.dto.RemoteFilePresignUploadDTO;
import com.target.ydbank.product.feign.dto.RemoteFilePresignVO;
import com.target.ydbank.product.feign.dto.RemoteFileVO;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * 产品文件网关实现：生成文件经预签名地址直传对象存储后登记元信息，上传文件只登记元信息。
 * <p>
 * 依据 R-031：产品服务不落地本地磁盘，也不整包经配置中心转发文件内容；
 * 同名文件按文件编码生成新版本（R-032）。
 */
@Component
public class ConfigProductFileGateway implements ProductFileGateway {

    /** 文本文件 MIME 类型 */
    private static final String TEXT_MIME_TYPE = "text/plain; charset=UTF-8";

    /** 生成文件类型 */
    private static final String FILE_TYPE_GENERATED = "GENERATED";

    /** 上传文件类型 */
    private static final String FILE_TYPE_UPLOADED = "UPLOADED";

    private final ConfigFileFeignClient configFileFeignClient;

    public ConfigProductFileGateway(ConfigFileFeignClient configFileFeignClient) {
        this.configFileFeignClient = configFileFeignClient;
    }

    @Override
    public Long generateDeclareFile(String fileName, String content, Long productId, String prodCode) {
        return generateFile(ProductConstants.FILE_CODE_DECLARE_APPROVAL + productId, fileName, content,
                ProductConstants.BIZ_TYPE_APPROVAL_FILE, String.valueOf(productId), prodCode);
    }

    @Override
    public Long generateIssueApprovalFile(String fileName, String content, Long productId, String prodCode) {
        return generateFile(ProductConstants.FILE_CODE_ISSUE_APPROVAL + productId, fileName, content,
                ProductConstants.BIZ_TYPE_ISSUE_APPROVAL_FILE, String.valueOf(productId), prodCode);
    }

    @Override
    public Long generateAttachmentFile(String fileName, String content, Long productId, String prodCode,
                                       String attachCode) {
        return generateFile(ProductConstants.FILE_CODE_ATTACHMENT + productId + "_" + attachCode, fileName, content,
                ProductConstants.BIZ_TYPE_ATTACHMENT, String.valueOf(productId), prodCode);
    }

    @Override
    public Long registerAttachmentFile(AttachmentUploadDTO upload, Long productId, String prodCode) {
        RemoteFileCommitDTO commit = buildCommit(ProductConstants.FILE_CODE_ATTACHMENT + productId + "_"
                        + upload.getAttachCode(), upload.getFileName(), upload.getStorageBucket(),
                upload.getStoragePath(), upload.getSizeBytes(), upload.getMimeType(), FILE_TYPE_UPLOADED,
                ProductConstants.BIZ_TYPE_ATTACHMENT, String.valueOf(productId), prodCode);
        RemoteFileVO file = unwrap(configFileFeignClient.commit(commit));
        return file == null ? null : file.getId();
    }

    @Override
    public Long registerDocTemplateFile(DocTemplateUploadDTO upload, Long templateId) {
        RemoteFileCommitDTO commit = buildCommit(ProductConstants.FILE_CODE_DOC_TEMPLATE + templateId,
                upload.getFileName(), upload.getStorageBucket(), upload.getStoragePath(), upload.getSizeBytes(),
                upload.getMimeType(), FILE_TYPE_UPLOADED, ProductConstants.BIZ_TYPE_DOC_TEMPLATE,
                String.valueOf(templateId), upload.getTemplateCode());
        RemoteFileVO file = unwrap(configFileFeignClient.commit(commit));
        return file == null ? null : file.getId();
    }

    @Override
    public String presignDownload(Long fileId) {
        return unwrap(configFileFeignClient.presignDownload(fileId));
    }

    /**
     * 生成文件：申请预签名地址 → 直传内容 → 登记元信息。
     */
    private Long generateFile(String fileCode, String fileName, String content, String bizType, String bizId,
                              String bizNo) {
        RemoteFilePresignUploadDTO presignRequest = new RemoteFilePresignUploadDTO();
        presignRequest.setFileName(fileName);
        presignRequest.setBizType(bizType);
        presignRequest.setBizId(bizId);
        RemoteFilePresignVO presign = unwrap(configFileFeignClient.presignUpload(presignRequest));
        if (presign == null || presign.getUrl() == null || presign.getObjectName() == null) {
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_FILE_FAILED);
        }
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        upload(presign.getUrl(), bytes);
        RemoteFileCommitDTO commit = buildCommit(fileCode, fileName, presign.getBucket(),
                presign.getObjectName(), (long) bytes.length, TEXT_MIME_TYPE, FILE_TYPE_GENERATED, bizType, bizId,
                bizNo);
        RemoteFileVO file = unwrap(configFileFeignClient.commit(commit));
        return file == null ? null : file.getId();
    }

    private RemoteFileCommitDTO buildCommit(String fileCode, String fileName, String bucket, String objectName,
                                            Long sizeBytes, String mimeType, String fileType, String bizType,
                                            String bizId, String bizNo) {
        RemoteFileCommitDTO commit = new RemoteFileCommitDTO();
        commit.setFileCode(fileCode);
        commit.setFileName(fileName);
        commit.setStorageBucket(bucket);
        commit.setStoragePath(objectName);
        commit.setSizeBytes(sizeBytes);
        commit.setMimeType(mimeType);
        commit.setFileType(fileType);
        commit.setBizType(bizType);
        commit.setBizId(bizId);
        commit.setBizNo(bizNo);
        return commit;
    }

    /**
     * 预签名直传：内容写入对象存储，失败按文件生成失败返回。
     */
    private void upload(String url, byte[] content) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", TEXT_MIME_TYPE)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(content))
                .build();
        try {
            HttpResponse<Void> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BizException(ErrorCode.PRODUCT_APPROVAL_FILE_FAILED);
            }
        } catch (IOException ex) {
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_FILE_FAILED, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_FILE_FAILED, ex);
        }
    }

    private <T> T unwrap(Result<T> result) {
        if (result == null) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "配置文件契约无响应");
        }
        if (result.getCode() != Result.SUCCESS_CODE) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, result.getMsg());
        }
        return result.getData();
    }
}
