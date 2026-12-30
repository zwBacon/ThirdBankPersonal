package com.target.ydbank.config.platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.entity.PltCalendar;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 工作日历数据访问：日历表是工作日唯一判定依据（R-022）。
 */
@Mapper
public interface PltCalendarMapper extends BaseMapper<PltCalendar> {

    /** 查询日期区间内的日历配置 */
    @Select("SELECT * FROM plt_calendar WHERE cal_date BETWEEN #{startDate} AND #{endDate} "
            + "AND del_flag = 0 ORDER BY cal_date")
    List<PltCalendar> selectByDateRange(@Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate);

    /** 按日期查询当天日历配置，未配置返回空 */
    @Select("SELECT * FROM plt_calendar WHERE cal_date = #{calDate} AND del_flag = 0")
    PltCalendar selectByDate(@Param("calDate") LocalDate calDate);

    /** 查询指定年份已配置的日期，用于按年生成时跳过已存在日期 */
    @Select("SELECT cal_date FROM plt_calendar WHERE cal_date BETWEEN #{startDate} AND #{endDate} "
            + "AND del_flag = 0")
    List<LocalDate> selectConfiguredDates(@Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);
}
