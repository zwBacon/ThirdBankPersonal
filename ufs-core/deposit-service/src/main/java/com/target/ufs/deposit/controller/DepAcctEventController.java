package com.target.ufs.deposit.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.target.ufs.deposit.common.DepositMessageConstants;
import com.target.ufs.deposit.common.DepositPathConstants;
import com.target.ufs.deposit.common.Result;
import com.target.ufs.deposit.dto.request.EventCreateRequest;
import com.target.ufs.deposit.dto.request.EventPageRequest;
import com.target.ufs.deposit.dto.response.EventVO;
import com.target.ufs.deposit.entity.DepAcctEventEntity;
import com.target.ufs.deposit.service.DepAcctEventService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(DepositPathConstants.EVENT_BASE)
@Validated
public class DepAcctEventController {

    @Autowired
    private DepAcctEventService eventService;

    /**
     * 分页查询流水
     */
    @PostMapping(DepositPathConstants.PAGE)
    public Result<IPage<EventVO>> page(@RequestBody @Valid EventPageRequest request) {
        return Result.success(eventService.pageQuery(request));
    }

    /**
     * 根据事件ID查询流水详情
     */
    @GetMapping(DepositPathConstants.EVENT_DETAIL)
    public Result<EventVO> detail(@PathVariable Long eventId) {
        DepAcctEventEntity entity = eventService.getById(eventId);
        if (entity == null) {
            return Result.error(DepositMessageConstants.EVENT_NOT_EXIST);
        }
        EventVO vo = new EventVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }

    /**
     * 根据全局流水号查询
     */
    @GetMapping(DepositPathConstants.BY_GLOBAL_SN)
    public Result<EventVO> getByGlobalSn(@RequestParam String globalSn) {
        DepAcctEventEntity entity = eventService.getByGlobalSn(globalSn);
        if (entity == null) {
            return Result.error(DepositMessageConstants.GLOBAL_SN_NOT_FOUND);
        }
        EventVO vo = new EventVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }

    /**
     * 根据渠道流水号查询
     */
    @GetMapping(DepositPathConstants.BY_CHANNEL_SN)
    public Result<EventVO> getByChannelSn(@RequestParam String channelSn) {
        DepAcctEventEntity entity = eventService.getByChannelSn(channelSn);
        if (entity == null) {
            return Result.error(DepositMessageConstants.CHANNEL_SN_NOT_FOUND);
        }
        EventVO vo = new EventVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }

    /**
     * 记录流水（由核心交易系统调用，非对外暴露接口）
     * 生产环境建议加内部服务鉴权（如 @InternalApi）
     */
    @PostMapping(DepositPathConstants.RECORD)
    public Result<Boolean> record(@RequestBody @Valid EventCreateRequest request) {
        DepAcctEventEntity entity = new DepAcctEventEntity();
        BeanUtils.copyProperties(request, entity);
        boolean success = eventService.recordEvent(entity);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.RECORD_EVENT_FAILED);
    }

    /**
     * 冲正流水
     */
    @PostMapping(DepositPathConstants.REVERSE)
    public Result<Boolean> reverse(@RequestParam Long origEventId, @RequestBody @Valid EventCreateRequest request) {
        // 注意：冲正请求的 dcFlag 需要与原始流水相反，业务层会自动处理
        DepAcctEventEntity entity = new DepAcctEventEntity();
        BeanUtils.copyProperties(request, entity);
        // 冲正时，eventTime 使用当前时间，acctDate 使用当前日期
        entity.setEventTime(LocalDateTime.now());
        entity.setAcctDate(LocalDate.now());
        boolean success = eventService.reverseEvent(origEventId, entity);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.REVERSE_FAILED);
    }

    /**
     * 查询某账户在指定会计日期的流水（日终对账用）
     */
    @GetMapping(DepositPathConstants.ACCOUNT_DATE)
    public Result<List<DepAcctEventEntity>> listByAccountAndDate(
            @PathVariable Long acctId,
            @PathVariable String acctDate) {
        LocalDate date = LocalDate.parse(acctDate);
        return Result.success(eventService.listByAcctAndDate(acctId, date));
    }

    /**
     * 查询某账户在时间范围内的流水
     */
    @PostMapping(DepositPathConstants.ACCOUNT_TIME_RANGE)
    public Result<List<DepAcctEventEntity>> listByAccountAndTimeRange(
            @PathVariable Long acctId,
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start);
        LocalDateTime endTime = LocalDateTime.parse(end);
        return Result.success(eventService.listByAcctAndTimeRange(acctId, startTime, endTime));
    }

    // ⚠️ 注意：没有提供 update 和 delete 接口
}
