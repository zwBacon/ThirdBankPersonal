package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 产品提交审批结果：返回产品最新状态、审批实例与审批单文件。
 */
@Data
public class ProductSubmitResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    private Long productId;

    /** 产品状态 */
    private String prodStatus;

    /** 审批实例 ID */
    private Long instanceId;

    /** 审批实例编号 */
    private String instanceNo;

    /** 审批实例状态 */
    private String approvalStatus;

    /** 审批单文件 ID，无可用模板时为空 */
    private Long approvalFileId;
}
