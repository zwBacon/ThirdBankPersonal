package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文件生成批次视图：接口返回批次号，页面按批次轮询进度（R-028）。
 */
@Data
public class GenBatchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次 ID */
    private Long id;

    /** 批次号 */
    private String batchNo;

    /** 批次状态：PENDING / RUNNING / SUCCESS / PARTIAL / FAILED */
    private String status;

    /** 应生成总数 */
    private Integer totalCount;

    /** 成功数 */
    private Integer successCount;

    /** 失败数 */
    private Integer failCount;

    /** 批次开始时间 */
    private LocalDateTime startTime;

    /** 批次结束时间 */
    private LocalDateTime endTime;

    /** 明细进度 */
    private List<GenDetailVO> details;
}
