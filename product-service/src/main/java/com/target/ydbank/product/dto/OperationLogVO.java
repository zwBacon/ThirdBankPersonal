package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品看板最近操作动态项。
 */
@Data
public class OperationLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日志 ID */
    private Long id;

    /** 操作类型 */
    private String operateType;

    /** 目标对象类型 */
    private String targetType;

    /** 目标对象 ID */
    private String targetId;

    /** 目标对象名称 */
    private String targetName;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作时间 */
    private LocalDateTime operateTime;

    /** 备注 */
    private String remark;
}
