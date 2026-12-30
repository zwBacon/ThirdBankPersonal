package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文件生成明细视图。
 */
@Data
public class GenDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 明细 ID */
    private Long id;

    /** 附件编码 */
    private String attachCode;

    /** 生成状态 */
    private String status;

    /** 文件 ID */
    private Long fileId;

    /** 失败原因 */
    private String failReason;

    /** 重试次数 */
    private Integer retryCount;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;
}
