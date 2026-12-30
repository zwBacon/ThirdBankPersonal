package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文件生成批次，对应 prd_gen_batch：一键生成附件为异步批次任务，接口返回批次号供页面轮询（R-028）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_gen_batch")
public class PrdGenBatch extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 批次号，业务唯一 */
    private String batchNo;

    /** 业务类型，如 PRODUCT_ATTACHMENT */
    private String bizType;

    /** 所属产品 ID */
    private Long productId;

    /** 生成类型：ATTACHMENT-附件 / DOC-文档 */
    private String genType;

    /** 应生成总数 */
    private Integer totalCount;

    /** 成功数 */
    private Integer successCount;

    /** 失败数 */
    private Integer failCount;

    /** 批次状态：PENDING / RUNNING / SUCCESS / PARTIAL / FAILED */
    private String status;

    /** 批次开始时间 */
    private LocalDateTime startTime;

    /** 批次结束时间 */
    private LocalDateTime endTime;

    /** 备注 */
    private String remark;
}
