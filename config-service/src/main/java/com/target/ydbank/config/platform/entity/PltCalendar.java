package com.target.ydbank.config.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 工作日历，对应 plt_calendar：各模块独立维护，module_code + 日期唯一，
 * 是工作日判定的唯一依据（R-022）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_calendar")
public class PltCalendar extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 日历日期 */
    private LocalDate calDate;

    /** 是否工作日：1-工作日 / 0-非工作日 */
    private Integer workFlag;

    /** 节假日或调休名称 */
    private String holidayName;

    /** 备注 */
    private String remark;
}
