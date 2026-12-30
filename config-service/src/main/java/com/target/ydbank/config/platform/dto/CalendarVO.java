package com.target.ydbank.config.platform.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 工作日历视图对象。
 */
@Data
public class CalendarVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日历配置 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 日历日期 */
    private LocalDate calDate;

    /** 是否工作日：1-工作日 / 0-非工作日 */
    private Integer workFlag;

    /** 节假日或调休名称 */
    private String holidayName;

    /** 备注 */
    private String remark;

    /** 乐观锁版本号 */
    private Integer version;
}
