package com.target.ufs.deposit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.target.ufs.deposit.common.DepositConstants;
import com.target.ufs.deposit.common.DepositMessageConstants;
import com.target.ufs.deposit.dto.request.EventPageRequest;
import com.target.ufs.deposit.dto.response.EventVO;
import com.target.ufs.deposit.entity.DepAcctEventEntity;
import com.target.ufs.deposit.enums.DcFlagEnum;
import com.target.ufs.deposit.enums.ProcStatusEnum;
import com.target.ufs.deposit.mapper.DepAcctEventMapper;
import com.target.ufs.deposit.service.DepAcctEventService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DepAcctEventServiceImpl extends ServiceImpl<DepAcctEventMapper, DepAcctEventEntity> implements DepAcctEventService {

    @Override
    @Transactional
    public boolean recordEvent(DepAcctEventEntity entity) {
        // 必填字段校验：全局流水号、事件时间、会计日期
        if (!StringUtils.hasText(entity.getGlobalSn())) {
            throw new RuntimeException(DepositMessageConstants.GLOBAL_SN_NOT_BLANK);
        }
        if (entity.getEventTime() == null) {
            entity.setEventTime(LocalDateTime.now());
        }
        if (entity.getAcctDate() == null) {
            entity.setAcctDate(LocalDate.now());
        }
        // 默认状态为待处理
        if (entity.getProcStatus() == null) {
            entity.setProcStatus(ProcStatusEnum.PENDING.getCode());
        }
        // 默认冲正标志为0
        if (entity.getReverseFlag() == null) {
            entity.setReverseFlag(DepositConstants.REVERSE_FLAG_NORMAL);
        }
        // 默认手续费为0
        if (entity.getFeeAmt() == null) {
            entity.setFeeAmt(BigDecimal.ZERO);
        }
        return this.save(entity);
    }

    @Override
    @Transactional
    public boolean reverseEvent(Long origEventId, DepAcctEventEntity reverseEntity) {
        // 1. 查询原流水是否存在且未被冲正
        DepAcctEventEntity orig = this.getById(origEventId);
        if (orig == null) {
            throw new RuntimeException(DepositMessageConstants.ORIG_EVENT_NOT_EXIST);
        }
        if (orig.getReverseFlag() == DepositConstants.REVERSE_FLAG_REVERSED) {
            throw new RuntimeException(DepositMessageConstants.ORIG_EVENT_ALREADY_REVERSED);
        }

        // 2. 设置冲正关联信息
        reverseEntity.setOrigEventId(origEventId);
        reverseEntity.setReverseFlag(DepositConstants.REVERSE_FLAG_REVERSED);          // 冲正标志置1
        // 反向流水：借贷标志取反（D<->C）
        if (DcFlagEnum.D.getCode().equals(orig.getDcFlag())) {
            reverseEntity.setDcFlag(DcFlagEnum.C.getCode());
        } else {
            reverseEntity.setDcFlag(DcFlagEnum.D.getCode());
        }
        // 金额不变，但余额为原始余额（需业务层计算，这里仅示例）
        // 一般冲正时 balBefore = orig.balBefore, balAfter = orig.balBefore（恢复余额）
        // 简化处理，由调用方传入完整 reverseEntity

        // 3. 插入反向流水
        boolean saved = this.save(reverseEntity);

        // 4. 更新原始流水的冲正标志为已冲正
        if (saved) {
            DepAcctEventEntity updateOrig = new DepAcctEventEntity();
            updateOrig.setEventId(origEventId);
            updateOrig.setReverseFlag(DepositConstants.REVERSE_FLAG_REVERSED);
            updateOrig.setProcStatus(ProcStatusEnum.REVERSED.getCode()); // 已冲正
            this.updateById(updateOrig);
        }
        return saved;
    }

    @Override
    public IPage<EventVO> pageQuery(EventPageRequest request) {
        Page<DepAcctEventEntity> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<DepAcctEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctEventEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED);

        // 账户ID精确查询
        if (request.getAcctId() != null) {
            wrapper.eq(DepAcctEventEntity::getAcctId, request.getAcctId());
        }
        // 事件类型
        if (request.getEventType() != null) {
            wrapper.eq(DepAcctEventEntity::getEventType, request.getEventType());
        }
        // 处理状态
        if (request.getProcStatus() != null) {
            wrapper.eq(DepAcctEventEntity::getProcStatus, request.getProcStatus());
        }
        // 会计日期范围
        if (request.getStartDate() != null) {
            wrapper.ge(DepAcctEventEntity::getAcctDate, request.getStartDate());
        }
        if (request.getEndDate() != null) {
            wrapper.le(DepAcctEventEntity::getAcctDate, request.getEndDate());
        }
        // 全局流水号精确查询（通常用于运维排查）
        if (StringUtils.hasText(request.getGlobalSn())) {
            wrapper.eq(DepAcctEventEntity::getGlobalSn, request.getGlobalSn());
        }
        // 渠道流水号精确查询
        if (StringUtils.hasText(request.getChannelSn())) {
            wrapper.eq(DepAcctEventEntity::getChannelSn, request.getChannelSn());
        }

        // 按时间倒序（最新优先）
        wrapper.orderByDesc(DepAcctEventEntity::getEventTime);

        IPage<DepAcctEventEntity> entityPage = this.page(page, wrapper);

        return entityPage.convert(entity -> {
            EventVO vo = new EventVO();
            BeanUtils.copyProperties(entity, vo);
            return vo;
        });
    }

    @Override
    public DepAcctEventEntity getByGlobalSn(String globalSn) {
        LambdaQueryWrapper<DepAcctEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctEventEntity::getGlobalSn, globalSn)
               .eq(DepAcctEventEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED);
        return this.getOne(wrapper);
    }

    @Override
    public DepAcctEventEntity getByChannelSn(String channelSn) {
        LambdaQueryWrapper<DepAcctEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctEventEntity::getChannelSn, channelSn)
               .eq(DepAcctEventEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED);
        return this.getOne(wrapper);
    }

    @Override
    public List<DepAcctEventEntity> listByAcctAndDate(Long acctId, LocalDate acctDate) {
        LambdaQueryWrapper<DepAcctEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctEventEntity::getAcctId, acctId)
               .eq(DepAcctEventEntity::getAcctDate, acctDate)
               .eq(DepAcctEventEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED)
               .orderByAsc(DepAcctEventEntity::getEventTime);
        return this.list(wrapper);
    }

    @Override
    public List<DepAcctEventEntity> listByAcctAndTimeRange(Long acctId, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<DepAcctEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctEventEntity::getAcctId, acctId)
               .ge(DepAcctEventEntity::getEventTime, start)
               .le(DepAcctEventEntity::getEventTime, end)
               .eq(DepAcctEventEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED)
               .orderByAsc(DepAcctEventEntity::getEventTime);
        return this.list(wrapper);
    }

    // ⚠️ 以下方法被显式屏蔽（流水不可修改/删除）
    @Override
    public boolean updateById(DepAcctEventEntity entity) {
        throw new UnsupportedOperationException(DepositMessageConstants.EVENT_NOT_MODIFIABLE);
    }

}
