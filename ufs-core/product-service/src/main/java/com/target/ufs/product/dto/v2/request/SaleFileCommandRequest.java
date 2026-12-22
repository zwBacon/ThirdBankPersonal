package com.target.ufs.product.dto.v2.request;

import lombok.Data;

import java.util.List;

/**
 * 1+9 生成 / 上传 / 豁免 / 复核请求体（契约 §2.7）。
 */
@Data
public class SaleFileCommandRequest {

    private Integer expectedVersion;
    private String idempotencyKey;
    private String paramVersionId;
    /** generate 专用：为空表示全部应生成项 */
    private List<String> itemCodes;
    /** upload / waive / verify 必填 */
    private String itemCode;
    private String fileId;
    private String fileName;
    private String fileUrl;
    private String fileSize;
    private String mimeType;
    private String fileHash;
    /** verify 专用：PASSED / FAILED */
    private String result;
    private String remark;
    /** waive 专用 */
    private String reason;
    private String approvalRef;
}
