package com.target.ufs.deposit.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.deposit.dto.request.EventPageRequest;
import com.target.ufs.deposit.dto.response.EventVO;
import com.target.ufs.deposit.entity.DepAcctEventEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface DepAcctEventService extends IService<DepAcctEventEntity> {

    /**
     * 记录交易流水（新增）
     * ⚠️ 注意：此方法仅用于插入，流水一旦生成不可修改
     */
    boolean recordEvent(DepAcctEventEntity entity);

    /**
     * 冲正交易（插入一条反向流水，关联 origEventId）
     */
    boolean reverseEvent(Long origEventId, DepAcctEventEntity reverseEntity);

    /**
     * 分页查询流水（按账户、日期范围、事件类型等）
     */
    IPage<EventVO> pageQuery(EventPageRequest request);

    /**
     * 根据全局流水号查询（分布式链路追踪）
     */
    DepAcctEventEntity getByGlobalSn(String globalSn);

    /**
     * 根据渠道流水号查询
     */
    DepAcctEventEntity getByChannelSn(String channelSn);

    /**
     * 查询某账户在某会计日期的所有流水
     */
    List<DepAcctEventEntity> listByAcctAndDate(Long acctId, LocalDate acctDate);

    /**
     * 查询某账户在时间段内的流水（用于日终对账）
     */
    List<DepAcctEventEntity> listByAcctAndTimeRange(Long acctId, LocalDateTime start, LocalDateTime end);

    // ⚠️ 注意：没有提供 update 和 delete 方法（流水不可变）
}