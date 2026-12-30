package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 审批委托，对应 plt_approval_delegate：委托期内任务同时可由被委托人处理，委托不得形成环。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_delegate")
public class PltApprovalDelegate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 委托人 userId */
    private Long delegatorId;

    /** 被委托人 userId */
    private Long delegateeId;

    /** 委托业务类型，为空表示全部业务类型 */
    private String bizType;

    /** 委托生效开始日期 */
    private LocalDate startDate;

    /** 委托生效结束日期 */
    private LocalDate endDate;

    /** 状态：ENABLED / DISABLED / REVOKED */
    private String status;

    /** 备注 */
    private String remark;
}
