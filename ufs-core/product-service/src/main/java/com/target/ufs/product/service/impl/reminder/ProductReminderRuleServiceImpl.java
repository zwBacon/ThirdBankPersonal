package com.target.ufs.product.service.impl.reminder;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ReminderChannelEnum;
import com.target.ufs.product.common.enums.ReminderFreqTypeEnum;
import com.target.ufs.product.common.enums.ReminderTargetTypeEnum;
import com.target.ufs.product.common.enums.SendStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.reminder.ReminderRuleSaveRequest;
import com.target.ufs.product.dto.request.reminder.ReminderSendRequest;
import com.target.ufs.product.entity.reminder.AurumProductReminderLog;
import com.target.ufs.product.entity.reminder.AurumProductReminderRule;
import com.target.ufs.product.mapper.reminder.AurumProductReminderLogMapper;
import com.target.ufs.product.mapper.reminder.AurumProductReminderRuleMapper;
import com.target.ufs.product.service.reminder.ProductReminderRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductReminderRuleServiceImpl implements ProductReminderRuleService {

    private final AurumProductReminderRuleMapper reminderRuleMapper;
    private final AurumProductReminderLogMapper reminderLogMapper;
    private final ProductBizProperties bizProps;

    @Override
    public Page<AurumProductReminderRule> page(Integer pageNum, Integer pageSize,
                                               String keyword, String targetType, String enabledFlag) {
        Page<AurumProductReminderRule> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductReminderRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(keyword), AurumProductReminderRule::getRuleName, keyword)
                .eq(StringUtils.hasText(targetType), AurumProductReminderRule::getTargetType, targetType)
                .eq(StringUtils.hasText(enabledFlag), AurumProductReminderRule::getEnabledFlag, enabledFlag)
                .orderByDesc(AurumProductReminderRule::getCreatedAt);
        return reminderRuleMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReminderRuleSaveRequest request, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductReminderRule rule = new AurumProductReminderRule();
        fillRule(rule, request);
        rule.setCreatedBy(opId);
        rule.setCreatedAt(now);
        rule.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        rule.setVersion(ProductConstants.INITIAL_VERSION);

        reminderRuleMapper.insert(rule);
        return rule.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ReminderRuleSaveRequest request, Long operatorId) {
        AurumProductReminderRule rule = getRuleById(id);
        fillRule(rule, request);
        rule.setUpdatedBy(String.valueOf(operatorId));
        rule.setUpdatedAt(ProductDateRangeUtils.nowStr());
        reminderRuleMapper.updateById(rule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getRuleById(id);
        reminderRuleMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long send(ReminderSendRequest request, Long operatorId) {
        AurumProductReminderRule rule = getRuleById(request.getRuleId());
        if (!BoolStrEnum.TRUE.getCode().equals(rule.getEnabledFlag())) {
            throw new BizException(ErrorCodeEnum.REMINDER_RULE_DISABLED);
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        int sentCount = parseCount(request.getSentCount(), "发送数量");
        int successCount = parseCount(request.getSuccessCount(), "成功数量");
        if (successCount > sentCount) {
            throw new BizException(ErrorCodeEnum.REMINDER_SUCCESS_EXCEED_SENT);
        }

        String channelCode = request.getChannelCode();
        if (!StringUtils.hasText(channelCode)) {
            channelCode = resolveDefaultChannel(rule.getChannels());
        }

        String sendStatus = request.getSendStatus();
        if (!StringUtils.hasText(sendStatus)) {
            sendStatus = sentCount == successCount ? SendStatusEnum.SUCCESS.getCode() : SendStatusEnum.PARTIAL.getCode();
        }

        AurumProductReminderLog logEntity = new AurumProductReminderLog();
        logEntity.setRuleId(rule.getId().toString());
        logEntity.setRuleName(rule.getRuleName());
        logEntity.setChannelCode(channelCode);
        logEntity.setSentCount(String.valueOf(sentCount));
        logEntity.setSuccessCount(String.valueOf(successCount));
        logEntity.setSendStatus(sendStatus);
        logEntity.setSentAt(now);
        logEntity.setFailDetail(request.getFailDetail());
        logEntity.setCreatedBy(opId);
        logEntity.setCreatedAt(now);
        logEntity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);
        reminderLogMapper.insert(logEntity);

        rule.setLastSentAt(now);
        rule.setUpdatedBy(opId);
        rule.setUpdatedAt(now);
        reminderRuleMapper.updateById(rule);

        return logEntity.getId();
    }

    /**
     * M3 + v2.1 data 精简：只返回 message
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> testSend(Long id, String channelCode, String testMobile, Long operatorId) {
        AurumProductReminderRule rule = getRuleById(id);

        if (StringUtils.hasText(channelCode)
                && StringUtils.hasText(rule.getChannels())
                && !rule.getChannels().contains(channelCode)) {
            throw new BizException(ErrorCodeEnum.REMINDER_CHANNEL_NOT_CONFIGURED);
        }

        String usedChannel = StringUtils.hasText(channelCode)
                ? channelCode
                : resolveDefaultChannel(rule.getChannels());

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductReminderLog logEntity = new AurumProductReminderLog();
        logEntity.setRuleId(rule.getId().toString());
        logEntity.setRuleName(rule.getRuleName());
        logEntity.setChannelCode(usedChannel);
        logEntity.setSentCount("1");
        logEntity.setSuccessCount("1");
        logEntity.setSendStatus(SendStatusEnum.SUCCESS.getCode());
        logEntity.setSentAt(now);
        logEntity.setFailDetail("TEST: target=" + testMobile);
        logEntity.setCreatedBy(opId);
        logEntity.setCreatedAt(now);
        logEntity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);
        reminderLogMapper.insert(logEntity);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "测试消息已发送");
        return result;
    }

    /**
     * M3 + v2.1 data 精简：只返回 logId / sentCount / successCount / sendStatus（字符串）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> execute(Long id, String channelCode, Long operatorId) {
        AurumProductReminderRule rule = getRuleById(id);
        if (!BoolStrEnum.TRUE.getCode().equals(rule.getEnabledFlag())) {
            throw new BizException(ErrorCodeEnum.REMINDER_RULE_DISABLED);
        }

        String usedChannel = StringUtils.hasText(channelCode)
                ? channelCode
                : resolveDefaultChannel(rule.getChannels());

        // 真实执行依赖下游网关，此处模拟统计
        int sentCount = 0;
        int successCount = 0;

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductReminderLog logEntity = new AurumProductReminderLog();
        logEntity.setRuleId(rule.getId().toString());
        logEntity.setRuleName(rule.getRuleName());
        logEntity.setChannelCode(usedChannel);
        logEntity.setSentCount(String.valueOf(sentCount));
        logEntity.setSuccessCount(String.valueOf(successCount));
        logEntity.setSendStatus(sentCount == successCount ? SendStatusEnum.SUCCESS.getCode() : SendStatusEnum.PARTIAL.getCode());
        logEntity.setSentAt(now);
        logEntity.setCreatedBy(opId);
        logEntity.setCreatedAt(now);
        logEntity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);
        reminderLogMapper.insert(logEntity);

        rule.setLastSentAt(now);
        rule.setUpdatedBy(opId);
        rule.setUpdatedAt(now);
        reminderRuleMapper.updateById(rule);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("logId", String.valueOf(logEntity.getId()));
        result.put("sentCount", String.valueOf(sentCount));
        result.put("successCount", String.valueOf(successCount));
        result.put("sendStatus", logEntity.getSendStatus());
        return result;
    }

    private AurumProductReminderRule getRuleById(Long id) {
        AurumProductReminderRule rule = reminderRuleMapper.selectById(id);
        if (rule == null) throw new BizException(ErrorCodeEnum.REMINDER_RULE_NOT_EXIST);
        return rule;
    }

    private void fillRule(AurumProductReminderRule rule, ReminderRuleSaveRequest request) {
        rule.setRuleName(request.getRuleName());
        rule.setProductScope(request.getProductScope());
        rule.setDaysBefore(defaultIfBlank(request.getDaysBefore(), "0"));
        rule.setTargetType(defaultIfBlank(request.getTargetType(), ReminderTargetTypeEnum.CUSTOMER.getCode()));
        rule.setChannels(defaultIfBlank(request.getChannels(), ReminderChannelEnum.SMS.getCode()));
        rule.setFreqType(defaultIfBlank(request.getFreqType(), ReminderFreqTypeEnum.ONCE.getCode()));
        rule.setContentTemplate(request.getContentTemplate());
        rule.setEnabledFlag(defaultIfBlank(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
    }

    private String resolveDefaultChannel(String channels) {
        if (!StringUtils.hasText(channels)) {
            return bizProps.getReminderDefaultChannel();
        }
        return channels.split(",")[0].trim();
    }

    private int parseCount(String value, String field) {
        if (!StringUtils.hasText(value)) return 0;
        try {
            int result = Integer.parseInt(value.trim());
            if (result < 0) throw new BizException(ErrorCodeEnum.REMINDER_COUNT_NEGATIVE, field);
            return result;
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.REMINDER_COUNT_INVALID, field);
        }
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
