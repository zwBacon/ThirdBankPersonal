package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.ProductFileCatalogVO;
import com.target.ydbank.product.dto.ProductFileQueryDTO;
import com.target.ydbank.product.dto.ProductFileVO;

/**
 * 产品文件管理服务（《产品中心》11.7）。
 * <p>
 * 管理产品全部文件（审批单与产品附件）：查询、生成、删除、上传、预览、下载、
 * 一键生成全部附件、版本管理、重新生成、生成批次查询。
 */
public interface ProductFileService {

    /**
     * 产品文件清单：按产品列示全部应有文件（审批单与各附件类型），含尚未生成的行与可执行操作。
     */
    ProductFileCatalogVO catalog(Long productId);

    /**
     * 产品文件分页查询，支持按文件业务编码查询历史版本。
     */
    Page<ProductFileVO> page(ProductFileQueryDTO query);

    /**
     * 单附件生成（完整性门禁后同步执行，R-026）。
     */
    GenBatchVO generateAttachment(Long productId, AttachmentGenerateDTO dto, String idempotentKey);

    /**
     * 一键生成全部附件：异步批次，返回批次号供页面轮询（R-028）。
     */
    GenBatchVO generateAll(Long productId, String idempotentKey);

    /**
     * 上传附件登记（R-031：只登记已直传文件元信息）。
     *
     * @return 生成明细 ID
     */
    Long upload(Long productId, AttachmentUploadDTO dto, String idempotentKey);

    /**
     * 生成批次查询。
     */
    GenBatchVO getBatch(Long productId, Long batchId);

    /**
     * 批次续生成：失败明细复位后异步重跑（R-028）。
     */
    GenBatchVO retryBatch(Long productId, Long batchId, String idempotentKey);

    /**
     * 删除文件：被审批引用的文件不可删除（R-032）。
     */
    void delete(Long productId, Long fileRecordId, String idempotentKey);

    /**
     * 重新生成附件：同名文件生成新版本并保留历史（R-032）。
     *
     * @return 新登记文件 ID
     */
    Long regenerate(Long productId, Long fileRecordId, String idempotentKey);

    /**
     * 预览文件：返回预签名地址（R-031）。
     */
    String preview(Long productId, Long fileRecordId);

    /**
     * 下载文件：返回预签名地址（R-031）。
     */
    String download(Long productId, Long fileRecordId);
}
