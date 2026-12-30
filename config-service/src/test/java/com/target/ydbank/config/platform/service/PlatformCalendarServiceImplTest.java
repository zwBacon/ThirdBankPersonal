package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.CalendarUpdateDTO;
import com.target.ydbank.config.platform.entity.PltCalendar;
import com.target.ydbank.config.platform.mapper.PltCalendarMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 工作日单元测试，覆盖 R-022（日历表是工作日唯一判定依据）、按年生成、复制上年配置。
 */
@ExtendWith(MockitoExtension.class)
class PlatformCalendarServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-calendar-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    @Mock
    private PltCalendarMapper pltCalendarMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private PlatformCalendarServiceImpl calendarService;

    @BeforeEach
    void setUp() {
        calendarService = new PlatformCalendarServiceImpl(pltCalendarMapper, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
    }

    // ==================== R-022 ====================

    @Test
    @DisplayName("R-022 工作日判定：以日历表记录为准，周末也可为工作日")
    void isWorkdayShouldFollowCalendarTable() {
        LocalDate saturday = LocalDate.of(2026, 2, 14);
        when(pltCalendarMapper.selectByDate(saturday)).thenReturn(day(saturday, 1, "调休上班"));
        assertTrue(calendarService.isWorkday(saturday), "调休配置为工作日时判定为工作日");

        LocalDate wednesday = LocalDate.of(2026, 10, 1);
        when(pltCalendarMapper.selectByDate(wednesday)).thenReturn(day(wednesday, 0, "国庆节"));
        assertFalse(calendarService.isWorkday(wednesday), "节假日配置为非工作日时判定为非工作日");
    }

    @Test
    @DisplayName("R-022 未配置日期不按星期推导，直接报工作日未配置")
    void isWorkdayShouldRejectUnconfiguredDate() {
        LocalDate date = LocalDate.of(2027, 1, 5);
        when(pltCalendarMapper.selectByDate(date)).thenReturn(null);

        BizException exception = assertThrows(BizException.class, () -> calendarService.isWorkday(date));

        assertEquals(ErrorCode.WORK_DATE_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("按年生成：整年 365 天，周末为非工作日，已配置日期不覆盖")
    void generateShouldCreateWholeYear() {
        when(pltCalendarMapper.selectConfiguredDates(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(LocalDate.of(2026, 1, 1)));

        int inserted = calendarService.generate(2026, IDEMPOTENT_KEY);

        assertEquals(364, inserted);
        ArgumentCaptor<PltCalendar> captor = ArgumentCaptor.forClass(PltCalendar.class);
        verify(pltCalendarMapper, times(364)).insert(captor.capture());
        PltCalendar saturday = captor.getAllValues().stream()
                .filter(day -> day.getCalDate().equals(LocalDate.of(2026, 1, 3)))
                .findFirst().orElseThrow();
        assertEquals(0, saturday.getWorkFlag().intValue(), "周六默认非工作日");
        assertEquals(MODULE_PRODUCT, saturday.getModuleCode());
    }

    @Test
    @DisplayName("批量设置周末：仅调整周末且已为非工作日的记录")
    void setWeekendShouldAdjustWeekendDays() {
        when(pltCalendarMapper.selectByDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(day(LocalDate.of(2026, 1, 3), 1, null),
                        day(LocalDate.of(2026, 1, 4), 0, null),
                        day(LocalDate.of(2026, 1, 5), 1, null)));
        when(pltCalendarMapper.updateById(any(PltCalendar.class))).thenReturn(1);

        int adjusted = calendarService.setWeekend(2026, IDEMPOTENT_KEY);

        assertEquals(1, adjusted, "仅周六原为工作日的记录被调整");
    }

    @Test
    @DisplayName("手动调整：写入节假日名称与工作日标记")
    void adjustShouldUpdateDay() {
        PltCalendar day = day(LocalDate.of(2026, 10, 1), 0, null);
        day.setId(9001L);
        when(pltCalendarMapper.selectById(9001L)).thenReturn(day);
        when(pltCalendarMapper.updateById(any(PltCalendar.class))).thenReturn(1);

        CalendarUpdateDTO dto = new CalendarUpdateDTO();
        dto.setWorkFlag(1);
        dto.setHolidayName("国庆调休");
        dto.setVersion(0);

        calendarService.adjust(9001L, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PltCalendar> captor = ArgumentCaptor.forClass(PltCalendar.class);
        verify(pltCalendarMapper).updateById(captor.capture());
        assertEquals(1, captor.getValue().getWorkFlag().intValue());
        assertEquals("国庆调休", captor.getValue().getHolidayName());
    }

    @Test
    @DisplayName("复制上年配置：按年位移写入，已配置日期跳过")
    void copyYearShouldShiftDates() {
        when(pltCalendarMapper.selectByDateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(List.of(day(LocalDate.of(2026, 1, 1), 0, "元旦"),
                        day(LocalDate.of(2026, 1, 3), 0, null)));
        when(pltCalendarMapper.selectConfiguredDates(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)))
                .thenReturn(List.of(LocalDate.of(2027, 1, 1)));

        int inserted = calendarService.copyYear(2026, 2027, IDEMPOTENT_KEY);

        assertEquals(1, inserted);
        ArgumentCaptor<PltCalendar> captor = ArgumentCaptor.forClass(PltCalendar.class);
        verify(pltCalendarMapper).insert(captor.capture());
        assertEquals(LocalDate.of(2027, 1, 3), captor.getValue().getCalDate());
        assertEquals(MODULE_PRODUCT, captor.getValue().getModuleCode());
    }

    @Test
    @DisplayName("复制上年配置：源年度与目标年度相同时拒绝")
    void copyYearShouldRejectSameYear() {
        BizException exception = assertThrows(BizException.class,
                () -> calendarService.copyYear(2026, 2026, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("日历查询：年份非法时拒绝")
    void listShouldRejectInvalidYear() {
        BizException exception = assertThrows(BizException.class, () -> calendarService.list(1900, null));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
    }

    private PltCalendar day(LocalDate date, int workFlag, String holidayName) {
        PltCalendar day = new PltCalendar();
        day.setModuleCode(MODULE_PRODUCT);
        day.setCalDate(date);
        day.setWorkFlag(workFlag);
        day.setHolidayName(holidayName);
        day.setVersion(0);
        day.setDelFlag(0);
        return day;
    }
}
