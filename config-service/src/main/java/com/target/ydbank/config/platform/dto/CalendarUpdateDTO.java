package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 日历手动调整请求：节假日与调休按日期调整工作日标记。
 */
@Data
public class CalendarUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否工作日：1-工作日 / 0-非工作日 */
    @NotNull(message = "是否工作日不能为空")
    @Min(value = 0, message = "是否工作日只能为 0 或 1")
    @Max(value = 1, message = "是否工作日只能为 0 或 1")
    private Integer workFlag;

    /** 节假日或调休名称 */
    @Size(max = 64, message = "节假日名称长度不能超过 64")
    private String holidayName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
