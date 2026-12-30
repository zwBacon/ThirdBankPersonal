package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.CalendarUpdateDTO;
import com.target.ydbank.config.platform.dto.CalendarVO;
import com.target.ydbank.config.platform.entity.PltCalendar;
import com.target.ydbank.config.platform.mapper.PltCalendarMapper;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 工作日管理实现。
 * <p>
 * 依据 R-022：工作日判定只读日历表，不做任何按周几推导的兜底；
 * 各模块日历独立维护，模块隔离由数据范围拦截器自动追加 module_code 条件（R-021）。
 */
@Service
public class PlatformCalendarServiceImpl implements PlatformCalendarService {

    /** 生成日历幂等业务类型 */
    private static final String BIZ_TYPE_GENERATE = "PLATFORM_CALENDAR_GENERATE";

    /** 批量设置周末幂等业务类型 */
    private static final String BIZ_TYPE_WEEKEND = "PLATFORM_CALENDAR_WEEKEND";

    /** 调整节假日幂等业务类型 */
    private static final String BIZ_TYPE_ADJUST = "PLATFORM_CALENDAR_ADJUST";

    /** 复制上年配置幂等业务类型 */
    private static final String BIZ_TYPE_COPY = "PLATFORM_CALENDAR_COPY";

    /** 工作日 */
    private static final int WORKDAY = 1;

    /** 非工作日 */
    private static final int NON_WORKDAY = 0;

    private final PltCalendarMapper pltCalendarMapper;

    private final StringRedisTemplate redisTemplate;

    public PlatformCalendarServiceImpl(PltCalendarMapper pltCalendarMapper, StringRedisTemplate redisTemplate) {
        this.pltCalendarMapper = pltCalendarMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<CalendarVO> list(Integer year, String moduleCode) {
        int targetYear = normalizeYear(year);
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> pltCalendarMapper.selectByDateRange(
                        LocalDate.of(targetYear, 1, 1), LocalDate.of(targetYear, 12, 31)))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generate(Integer year, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_GENERATE, idempotentKey, () -> {
            int targetYear = normalizeYear(year);
            LocalDate start = LocalDate.of(targetYear, 1, 1);
            LocalDate end = LocalDate.of(targetYear, 12, 31);
            String module = ModuleScope.current();
            Set<LocalDate> configured = new HashSet<>(pltCalendarMapper.selectConfiguredDates(start, end));
            int inserted = 0;
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                if (configured.contains(date)) {
                    continue;
                }
                PltCalendar entity = new PltCalendar();
                entity.setModuleCode(module);
                entity.setCalDate(date);
                entity.setWorkFlag(isWeekend(date) ? NON_WORKDAY : WORKDAY);
                pltCalendarMapper.insert(entity);
                inserted++;
            }
            return inserted;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int setWeekend(Integer year, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_WEEKEND, idempotentKey, () -> {
            int targetYear = normalizeYear(year);
            List<PltCalendar> days = pltCalendarMapper.selectByDateRange(
                    LocalDate.of(targetYear, 1, 1), LocalDate.of(targetYear, 12, 31));
            int adjusted = 0;
            for (PltCalendar day : days) {
                if (isWeekend(day.getCalDate()) && !Integer.valueOf(NON_WORKDAY).equals(day.getWorkFlag())) {
                    day.setWorkFlag(NON_WORKDAY);
                    pltCalendarMapper.updateById(day);
                    adjusted++;
                }
            }
            return adjusted;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjust(Long calendarId, CalendarUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_ADJUST, idempotentKey, () -> {
            PltCalendar existing = requireDay(calendarId);
            existing.setWorkFlag(dto.getWorkFlag());
            existing.setHolidayName(dto.getHolidayName());
            existing.setRemark(dto.getRemark());
            if (pltCalendarMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int copyYear(Integer fromYear, Integer toYear, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_COPY, idempotentKey, () -> {
            int source = normalizeYear(fromYear);
            int target = normalizeYear(toYear);
            if (source == target) {
                throw new BizException(ErrorCode.PARAM_INVALID);
            }
            String module = ModuleScope.current();
            List<PltCalendar> sourceDays = pltCalendarMapper.selectByDateRange(
                    LocalDate.of(source, 1, 1), LocalDate.of(source, 12, 31));
            Set<LocalDate> configured = new HashSet<>(pltCalendarMapper.selectConfiguredDates(
                    LocalDate.of(target, 1, 1), LocalDate.of(target, 12, 31)));
            int offset = target - source;
            int inserted = 0;
            for (PltCalendar sourceDay : sourceDays) {
                LocalDate targetDate = sourceDay.getCalDate().plusYears(offset);
                if (configured.contains(targetDate)) {
                    continue;
                }
                PltCalendar entity = new PltCalendar();
                entity.setModuleCode(module);
                entity.setCalDate(targetDate);
                entity.setWorkFlag(sourceDay.getWorkFlag());
                entity.setHolidayName(sourceDay.getHolidayName());
                entity.setRemark(sourceDay.getRemark());
                pltCalendarMapper.insert(entity);
                inserted++;
            }
            return inserted;
        });
    }

    @Override
    public boolean isWorkday(LocalDate date) {
        if (date == null) {
            throw new BizException(ErrorCode.PARAM_MISSING);
        }
        PltCalendar day = pltCalendarMapper.selectByDate(date);
        if (day == null) {
            throw new BizException(ErrorCode.WORK_DATE_NOT_FOUND);
        }
        return Integer.valueOf(WORKDAY).equals(day.getWorkFlag());
    }

    private PltCalendar requireDay(Long calendarId) {
        PltCalendar day = calendarId == null ? null : pltCalendarMapper.selectById(calendarId);
        if (day == null) {
            throw new BizException(ErrorCode.WORK_DATE_NOT_FOUND);
        }
        return day;
    }

    private boolean isWeekend(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    private int normalizeYear(Integer year) {
        int value = year == null ? LocalDate.now().getYear() : year;
        if (value < 1970 || value > 2999) {
            throw new BizException(ErrorCode.PARAM_INVALID);
        }
        return value;
    }

    private CalendarVO toVO(PltCalendar day) {
        CalendarVO vo = new CalendarVO();
        vo.setId(day.getId());
        vo.setModuleCode(day.getModuleCode());
        vo.setCalDate(day.getCalDate());
        vo.setWorkFlag(day.getWorkFlag());
        vo.setHolidayName(day.getHolidayName());
        vo.setRemark(day.getRemark());
        vo.setVersion(day.getVersion());
        return vo;
    }

    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
