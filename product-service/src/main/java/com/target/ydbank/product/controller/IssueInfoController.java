package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.IssueInfoVO;
import com.target.ydbank.product.dto.IssueSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.service.IssueInfoService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 产品发行信息补充接口。
 * <p>
 * 依据《产品中心》11.5：分组子表单分次保存、完整性校验、单个与一键生成附件（异步批次）、
 * 上传附件、提交发行审批。写操作统一携带幂等键（R-035）。
 */
@RestController
@RequestMapping("/product/issue")
@Validated
public class IssueInfoController {

    /** 所属页面菜单编码：产品发行信息补充 */
    private static final String PAGE_CODE = "PRODUCT_CONFIG_ISSUE_INFO";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final IssueInfoService issueInfoService;

    public IssueInfoController(IssueInfoService issueInfoService) {
        this.issueInfoService = issueInfoService;
    }

    /**
     * 发行信息补充页面数据。
     */
    @Permission(code = "PRODUCT_ISSUE_DETAIL", name = "产品发行信息查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{productId}")
    public Result<IssueInfoVO> get(@PathVariable("productId") Long productId) {
        return Result.ok(issueInfoService.get(productId));
    }

    /**
     * 分组保存发行信息（可分次保存）。
     */
    @Permission(code = "PRODUCT_ISSUE_SAVE", name = "产品发行信息保存",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{productId}")
    public Result<IssueCompletenessVO> save(@PathVariable("productId") Long productId,
                                            @Valid @RequestBody IssueSaveDTO dto,
                                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                            String idempotentKey) {
        return Result.ok(issueInfoService.save(productId, dto, idempotentKey));
    }

    /**
     * 完整性校验：返回未完成项供页面可视化展示（R-025）。
     */
    @Permission(code = "PRODUCT_ISSUE_QUERY", name = "产品发行完整性查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{productId}/completeness")
    public Result<IssueCompletenessVO> completeness(@PathVariable("productId") Long productId) {
        return Result.ok(issueInfoService.completeness(productId));
    }

    /**
     * 生成单个附件。
     */
    @Permission(code = "PRODUCT_ISSUE_ATTACHMENT_GENERATE", name = "产品附件生成",
            type = PermissionType.OTHER, page = PAGE_CODE)
    @PostMapping("/{productId}/attachments/generate")
    public Result<GenBatchVO> generateAttachment(@PathVariable("productId") Long productId,
                                                 @Valid @RequestBody AttachmentGenerateDTO dto,
                                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                                 String idempotentKey) {
        return Result.ok(issueInfoService.generateAttachment(productId, dto, idempotentKey));
    }

    /**
     * 一键生成全部附件：异步执行，返回批次号供轮询（R-028）。
     */
    @Permission(code = "PRODUCT_ISSUE_ATTACHMENT_GENERATE_ALL", name = "产品附件一键生成",
            type = PermissionType.OTHER, page = PAGE_CODE)
    @PostMapping("/{productId}/attachments/generate-all")
    public Result<GenBatchVO> generateAllAttachments(@PathVariable("productId") Long productId,
                                                     @RequestHeader(value = IDEMPOTENT_KEY_HEADER,
                                                             required = false) String idempotentKey) {
        return Result.ok(issueInfoService.generateAllAttachments(productId, idempotentKey));
    }

    /**
     * 上传附件登记：文件已直传对象存储，此处只登记元信息。
     */
    @Permission(code = "PRODUCT_ISSUE_ATTACHMENT_UPLOAD", name = "产品附件上传",
            type = PermissionType.OTHER, page = PAGE_CODE)
    @PostMapping("/{productId}/attachments/upload")
    public Result<Long> uploadAttachment(@PathVariable("productId") Long productId,
                                         @Valid @RequestBody AttachmentUploadDTO dto,
                                         @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                         String idempotentKey) {
        return Result.ok(issueInfoService.uploadAttachment(productId, dto, idempotentKey));
    }

    /**
     * 查询文件生成批次进度。
     */
    @Permission(code = "PRODUCT_ISSUE_BATCH_QUERY", name = "产品附件批次查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{productId}/batches/{batchId}")
    public Result<GenBatchVO> getBatch(@PathVariable("productId") Long productId,
                                       @PathVariable("batchId") Long batchId) {
        return Result.ok(issueInfoService.getBatch(productId, batchId));
    }

    /**
     * 续生成：失败明细复位后异步重跑（R-028）。
     */
    @Permission(code = "PRODUCT_ISSUE_ATTACHMENT_GENERATE", name = "产品附件生成",
            type = PermissionType.OTHER, page = PAGE_CODE)
    @PostMapping("/{productId}/batches/{batchId}/retry")
    public Result<GenBatchVO> retryBatch(@PathVariable("productId") Long productId,
                                         @PathVariable("batchId") Long batchId,
                                         @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                         String idempotentKey) {
        return Result.ok(issueInfoService.retryBatch(productId, batchId, idempotentKey));
    }

    /**
     * 提交发行审批：完整性与必需附件齐备后启动审批流。
     */
    @Permission(code = "PRODUCT_ISSUE_SUBMIT", name = "产品发行提交审批",
            type = PermissionType.TRADE, page = PAGE_CODE)
    @PostMapping("/{productId}/submit")
    public Result<ProductSubmitResultVO> submit(@PathVariable("productId") Long productId,
                                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                                String idempotentKey) {
        return Result.ok(issueInfoService.submit(productId, idempotentKey));
    }
}
