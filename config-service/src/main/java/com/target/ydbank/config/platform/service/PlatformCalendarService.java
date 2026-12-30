package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.CalendarUpdateDTO;
import com.target.ydbank.config.platform.dto.CalendarVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 工作日管理：按年生成日历、批量设置周末、手动调整节假日与调休、复制上年配置、查询。
 * <p>
 * 依据《平台能力》9.5、R-022：各模块工作日独立维护，日历表是工作日唯一判定依据。
 */
public interface PlatformCalendarService {

    /**
     * 查询某年份的日历配置。
     *
     * @param year       年份
     * @param moduleCode 目标模块，为空取当前模块；其他模块仅超级管理员可查
     */
    List<CalendarVO> list(Integer year, String moduleCode);

    /**
     * 按年生成日历：默认周一至周五为工作日，已配置日期不覆盖。
     *
     * @return 新生成天数
     */
    int generate(Integer year, String idempotentKey);

    /**
     * 批量设置该年度周末为非工作日。
     *
     * @return 调整天数
     */
    int setWeekend(Integer year, String idempotentKey);

    /**
     * 手动调整节假日与调休，只影响指定日期。
     */
    void adjust(Long calendarId, CalendarUpdateDTO dto, String idempotentKey);

    /**
     * 复制上一年度配置到目标年度，已配置日期不覆盖。
     *
     * @return 复制的天数
     */
    int copyYear(Integer fromYear, Integer toYear, String idempotentKey);

    /**
     * 判定是否工作日：唯一依据为日历表，未配置即报错（R-022）。
     */
    boolean isWorkday(LocalDate date);
}
