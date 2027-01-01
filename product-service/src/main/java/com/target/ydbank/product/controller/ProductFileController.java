package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.ProductFileCatalogVO;
import com.target.ydbank.product.dto.ProductFileQueryDTO;
import com.target.ydbank.product.dto.ProductFileVO;
import com.target.ydbank.product.service.ProductFileService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 产品文件管理接口。
 * <p>
 * 依据《产品中心》11.7：查询、生成、删除、下载、上传、预览、一键生成全部附件、
 * 版本管理、重新生成、生成批次查询；被审批引用的文件不可删除（R-032）。
 */
@RestController
@RequestMapping("/product/file")
@Validated
public class ProductFileController {

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ProductFileService productFileService;

    public ProductFileController(ProductFileService productFileService) {
        this.productFileService = productFileService;
    }

    /**
     * 产品文件清单：按产品列示全部应有文件（审批单与各附件类型），含尚未生成的行与可执行操作。
     */
    @Permission(code = "PRODUCT_FILE_LIST", name = "产品文件列表查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_FILE")
    @GetMapping("/{productId}/catalog")
    public Result<ProductFileCatalogVO> catalog(@PathVariable("productId") Long productId) {
        return Result.ok(productFileService.catalog(productId));
    }

    /**
     * 产品文件分页查询，按文件编码可查历史版本。
     */
    @Permission(code = "PRODUCT_FILE_LIST", name = "产品文件列表查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_FILE")
    @GetMapping
    public Result<Page<ProductFileVO>> page(@Valid ProductFileQueryDTO query) {
        return Result.ok(productFileService.page(query));
    }

    /**
     * 单附件生成。
     */
    @Permission(code = "PRODUCT_FILE_GENERATE", name = "产品文件生成",
            type = PermissionType.CREATE, page = "PRODUCT_CONFIG_FILE")
    @PostMapping("/{productId}/attachments/generate")
    public Result<GenBatchVO> generate(@PathVariable("productId") Long productId,
                                       @Valid @RequestBody AttachmentGenerateDTO dto,
                                       @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                       String idempotentKey) {
        return Result.ok(productFileService.generateAttachment(productId, dto, idempotentKey));
    }

    /**
     * 一键生成全部附件：异步批次，返回批次号供页面轮询（R-028）。
     */
    @Permission(code = "PRODUCT_FILE_GENERATE_ALL", name = "产品文件一键生成",
            type = PermissionType.CREATE, page = "PRODUCT_CONFIG_FILE")
    @PostMapping("/{productId}/attachments/generate-all")
    public Result<GenBatchVO> generateAll(@PathVariable("productId") Long productId,
                                          @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                          String idempotentKey) {
        return Result.ok(productFileService.generateAll(productId, idempotentKey));
    }

    /**
     * 上传附件登记：文件由前端经预签名地址直传对象存储（R-031）。
     */
    @Permission(code = "PRODUCT_FILE_UPLOAD", name = "产品文件上传",
            type = PermissionType.CREATE, page = "PRODUCT_CONFIG_FILE")
    @PostMapping("/{productId}/upload")
    public Result<Long> upload(@PathVariable("productId") Long productId,
                               @Valid @RequestBody AttachmentUploadDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(productFileService.upload(productId, dto, idempotentKey));
    }

    /**
     * 生成批次查询。
     */
    @Permission(code = "PRODUCT_FILE_BATCH_QUERY", name = "产品文件生成批次查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_FILE")
    @GetMapping("/{productId}/batches/{batchId}")
    public Result<GenBatchVO> getBatch(@PathVariable("productId") Long productId,
                                       @PathVariable("batchId") Long batchId) {
        return Result.ok(productFileService.getBatch(productId, batchId));
    }

    /**
     * 批次续生成：失败明细复位后异步重跑（R-028）。
     */
    @Permission(code = "PRODUCT_FILE_BATCH_RETRY", name = "产品文件批次续生成",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_FILE")
    @PostMapping("/{productId}/batches/{batchId}/retry")
    public Result<GenBatchVO> retryBatch(@PathVariable("productId") Long productId,
                                         @PathVariable("batchId") Long batchId,
                                         @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                         String idempotentKey) {
        return Result.ok(productFileService.retryBatch(productId, batchId, idempotentKey));
    }

    /**
     * 删除文件：被审批引用的文件不可删除（R-032）。
     */
    @Permission(code = "PRODUCT_FILE_DELETE", name = "产品文件删除",
            type = PermissionType.DELETE, page = "PRODUCT_CONFIG_FILE")
    @DeleteMapping("/{productId}/{fileRecordId}")
    public Result<Void> delete(@PathVariable("productId") Long productId,
                               @PathVariable("fileRecordId") Long fileRecordId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        productFileService.delete(productId, fileRecordId, idempotentKey);
        return Result.ok();
    }

    /**
     * 重新生成附件：同名文件生成新版本并保留历史（R-032）。
     */
    @Permission(code = "PRODUCT_FILE_REGENERATE", name = "产品文件重新生成",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_FILE")
    @PostMapping("/{productId}/{fileRecordId}/regenerate")
    public Result<Long> regenerate(@PathVariable("productId") Long productId,
                                   @PathVariable("fileRecordId") Long fileRecordId,
                                   @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                   String idempotentKey) {
        return Result.ok(productFileService.regenerate(productId, fileRecordId, idempotentKey));
    }

    /**
     * 预览文件：返回预签名地址（R-031）。
     */
    @Permission(code = "PRODUCT_FILE_PREVIEW", name = "产品文件预览",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_FILE")
    @GetMapping("/{productId}/{fileRecordId}/preview")
    public Result<String> preview(@PathVariable("productId") Long productId,
                                  @PathVariable("fileRecordId") Long fileRecordId) {
        return Result.ok(productFileService.preview(productId, fileRecordId));
    }

    /**
     * 下载文件：返回预签名地址（R-031）。
     */
    @Permission(code = "PRODUCT_FILE_DOWNLOAD", name = "产品文件下载",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_FILE")
    @GetMapping("/{productId}/{fileRecordId}/download")
    public Result<String> download(@PathVariable("productId") Long productId,
                                   @PathVariable("fileRecordId") Long fileRecordId) {
        return Result.ok(productFileService.download(productId, fileRecordId));
    }
}
