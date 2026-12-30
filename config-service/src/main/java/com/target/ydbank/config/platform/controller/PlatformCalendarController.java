package com.target.ydbank.config.platform.controller;

import com.target.ydbank.config.platform.dto.CalendarUpdateDTO;
import com.target.ydbank.config.platform.dto.CalendarVO;
import com.target.ydbank.config.platform.service.PlatformCalendarService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 工作日管理接口。
 * <p>
 * 依据《平台能力》9.5、R-022：各模块日历独立维护，日历表是工作日唯一判定依据。
 */
@RestController
@RequestMapping("/config/platform/calendar")
@Validated
public class PlatformCalendarController {

    /** 所属页面菜单编码：工作日管理 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_CALENDAR";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final PlatformCalendarService platformCalendarService;

    public PlatformCalendarController(PlatformCalendarService platformCalendarService) {
        this.platformCalendarService = platformCalendarService;
    }

    /**
     * 查询某年度日历配置。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_QUERY", name = "工作日历查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping
    public Result<List<CalendarVO>> list(@RequestParam(value = "year", required = false) Integer year,
                                         @RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(platformCalendarService.list(year, moduleCode));
    }

    /**
     * 按年生成日历，已配置日期不覆盖。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_GENERATE", name = "工作日历生成", type = PermissionType.CREATE,
            page = PAGE_CODE)
    @PostMapping("/generate")
    public Result<Integer> generate(@RequestParam("year") Integer year,
                                    @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                    String idempotentKey) {
        return Result.ok(platformCalendarService.generate(year, idempotentKey));
    }

    /**
     * 批量设置该年度周末为非工作日。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_WEEKEND", name = "周末批量设置", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/weekend")
    public Result<Integer> setWeekend(@RequestParam("year") Integer year,
                                      @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                      String idempotentKey) {
        return Result.ok(platformCalendarService.setWeekend(year, idempotentKey));
    }

    /**
     * 手动调整节假日与调休。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_ADJUST", name = "节假日调整", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/{calendarId}")
    public Result<Void> adjust(@PathVariable("calendarId") Long calendarId,
                               @Valid @RequestBody CalendarUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        platformCalendarService.adjust(calendarId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 复制上一年度配置到目标年度。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_COPY", name = "工作日历复制", type = PermissionType.CREATE,
            page = PAGE_CODE)
    @PostMapping("/copy")
    public Result<Integer> copyYear(@RequestParam("fromYear") Integer fromYear,
                                    @RequestParam("toYear") Integer toYear,
                                    @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                    String idempotentKey) {
        return Result.ok(platformCalendarService.copyYear(fromYear, toYear, idempotentKey));
    }

    /**
     * 判定指定日期是否工作日，唯一依据为日历表。
     */
    @Permission(code = "CONFIG_PLATFORM_CALENDAR_WORKDAY", name = "工作日判定", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/workday")
    public Result<Boolean> isWorkday(@RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                     LocalDate date) {
        return Result.ok(platformCalendarService.isWorkday(date));
    }
}
