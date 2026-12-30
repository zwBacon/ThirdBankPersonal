package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 新增审批委托请求：委托期内被委托人可处理委托人任务。
 */
@Data
public class DelegateAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 委托人 userId，为空时取当前登录用户 */
    private Long delegatorId;

    /** 被委托人 userId */
    @NotNull(message = "被委托人不能为空")
    private Long delegateeId;

    /** 委托业务类型，为空表示全部业务类型 */
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 生效开始日期 */
    @NotNull(message = "生效开始日期不能为空")
    private LocalDate startDate;

    /** 生效结束日期 */
    @NotNull(message = "生效结束日期不能为空")
    private LocalDate endDate;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
