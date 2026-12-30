package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 修改审批委托请求：委托人与被委托人不可修改，仅调整期限与业务类型。
 */
@Data
public class DelegateUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
