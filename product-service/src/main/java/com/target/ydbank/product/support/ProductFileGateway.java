package com.target.ydbank.product.support;

import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;

/**
 * 产品文件网关：屏蔽配置中心文件契约细节，文件经预签名直传对象存储（R-031）。
 */
public interface ProductFileGateway {

    /**
     * 生成产品申报审批单文件。
     *
     * @return 文件 ID
     */
    Long generateDeclareFile(String fileName, String content, Long productId, String prodCode);

    /**
     * 生成产品发行审批单文件。
     *
     * @return 文件 ID
     */
    Long generateIssueApprovalFile(String fileName, String content, Long productId, String prodCode);

    /**
     * 生成产品附件文件。
     *
     * @return 文件 ID
     */
    Long generateAttachmentFile(String fileName, String content, Long productId, String prodCode,
                                String attachCode);

    /**
     * 登记已直传的附件文件元信息。
     *
     * @return 文件 ID
     */
    Long registerAttachmentFile(AttachmentUploadDTO upload, Long productId, String prodCode);

    /**
     * 登记已直传的文档模板文件元信息（R-032：同名文件生成新版本）。
     *
     * @return 文件 ID
     */
    Long registerDocTemplateFile(DocTemplateUploadDTO upload, Long templateId);

    /**
     * 申请文件预签名下载地址，供预览与下载使用（R-031）。
     */
    String presignDownload(Long fileId);
}
