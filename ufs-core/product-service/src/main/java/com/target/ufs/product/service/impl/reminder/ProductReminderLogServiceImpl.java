package com.target.ufs.product.service.impl.reminder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.target.ufs.product.entity.reminder.AurumProductReminderLog;
import com.target.ufs.product.mapper.reminder.AurumProductReminderLogMapper;
import com.target.ufs.product.service.reminder.ProductReminderLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProductReminderLogServiceImpl implements ProductReminderLogService {

    private final AurumProductReminderLogMapper reminderLogMapper;

    @Override
    public Page<AurumProductReminderLog> page(Integer pageNum,
                                              Integer pageSize,
                                              Long ruleId,
                                              String sendStatus) {

        Page<AurumProductReminderLog> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<AurumProductReminderLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ruleId != null, AurumProductReminderLog::getRuleId,
                        ruleId == null ? null : String.valueOf(ruleId))
                .eq(StringUtils.hasText(sendStatus), AurumProductReminderLog::getSendStatus, sendStatus)
                .orderByDesc(AurumProductReminderLog::getSentAt);

        return reminderLogMapper.selectPage(page, wrapper);
    }
}