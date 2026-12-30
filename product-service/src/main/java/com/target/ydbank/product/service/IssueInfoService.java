package com.target.ydbank.product.service;

import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.IssueInfoVO;
import com.target.ydbank.product.dto.IssueSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;

/**
 * 产品发行信息补充服务。
 * <p>
 * 依据《产品中心》11.5 与《附录 C》：分组子表单分次保存与续写、完整性校验（R-025）、
 * 完整性后方可生成或上传附件（R-026）、完整后申报基础信息锁定（R-027）、
 * 附件一键生成为异步批次并支持续生成（R-028）、信息与必需附件齐备方可提交发行审批。
 */
public interface IssueInfoService {

    /**
     * 发行信息补充页面数据：分组字段、完整性结果与附件状态。
     */
    IssueInfoVO get(Long productId);

    /**
     * 分组保存发行要素（可分次保存），返回最新完整性判定结果。
     */
    IssueCompletenessVO save(Long productId, IssueSaveDTO dto, String idempotentKey);

    /**
     * 查询完整性判定结果。
     */
    IssueCompletenessVO completeness(Long productId);

    /**
     * 生成单个附件，返回批次进度（含文件 ID）。
     */
    GenBatchVO generateAttachment(Long productId, AttachmentGenerateDTO dto, String idempotentKey);

    /**
     * 一键生成全部可生成附件，异步执行并返回批次号供轮询。
     */
    GenBatchVO generateAllAttachments(Long productId, String idempotentKey);

    /**
     * 上传附件登记。
     *
     * @return 附件明细 ID
     */
    Long uploadAttachment(Long productId, AttachmentUploadDTO dto, String idempotentKey);

    /**
     * 查询批次进度。
     */
    GenBatchVO getBatch(Long productId, Long batchId);

    /**
     * 续生成：失败明细重置后重新执行。
     */
    GenBatchVO retryBatch(Long productId, Long batchId, String idempotentKey);

    /**
     * 提交发行审批：完整性与必需附件齐备校验通过后启动审批流。
     */
    ProductSubmitResultVO submit(Long productId, String idempotentKey);
}
