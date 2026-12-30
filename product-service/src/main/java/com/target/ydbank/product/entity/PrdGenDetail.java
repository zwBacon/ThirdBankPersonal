package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文件生成明细，对应 prd_gen_detail：记录批次内每个附件的生成状态，支持失败重试与续生成（R-028）。
 * <p>
 * 产品附件（生成或上传）统一以明细承载：成功明细即产品当前可用的附件记录，
 * 被审批引用的文件不删除，重新生成按附件编码追加新记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_gen_detail")
public class PrdGenDetail extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属生成批次 ID */
    private Long batchId;

    /** 所属产品 ID */
    private Long productId;

    /** 附件类型 ID */
    private Long attachTypeId;

    /** 附件类型编码快照 */
    private String attachCode;

    /** 生成目标类型 */
    private String targetType;

    /** 生成目标 ID */
    private String targetId;

    /** 生成或上传成功后的文件 ID */
    private Long fileId;

    /** 生成状态：PENDING / RUNNING / SUCCESS / FAILED / SKIPPED */
    private String status;

    /** 失败原因 */
    private String failReason;

    /** 重试次数 */
    private Integer retryCount;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 备注 */
    private String remark;
}
