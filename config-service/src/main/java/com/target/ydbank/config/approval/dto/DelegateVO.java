package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 审批委托视图。
 */
@Data
public class DelegateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 委托人 userId */
    private Long delegatorId;

    /** 委托人姓名 */
    private String delegatorName;

    /** 被委托人 userId */
    private Long delegateeId;

    /** 被委托人姓名 */
    private String delegateeName;

    /** 委托业务类型 */
    private String bizType;

    /** 生效开始日期 */
    private LocalDate startDate;

    /** 生效结束日期 */
    private LocalDate endDate;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    /** 乐观锁版本号 */
    private Integer version;
}
