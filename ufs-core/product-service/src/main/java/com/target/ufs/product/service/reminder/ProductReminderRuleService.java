package com.target.ufs.product.service.reminder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.reminder.ReminderRuleSaveRequest;
import com.target.ufs.product.dto.request.reminder.ReminderSendRequest;
import com.target.ufs.product.entity.reminder.AurumProductReminderRule;

import java.util.Map;

public interface ProductReminderRuleService {

    Page<AurumProductReminderRule> page(Integer pageNum, Integer pageSize,
                                        String keyword, String targetType, String enabledFlag);

    Long create(ReminderRuleSaveRequest request, Long operatorId);

    void update(Long id, ReminderRuleSaveRequest request, Long operatorId);

    void delete(Long id);

    /** 文档 3.18.7（降级）模拟发送 */
    Long send(ReminderSendRequest request, Long operatorId);

    /** 文档 3.18.5 测试发送：向当前操作人发送（M3：testTarget → testMobile） */
    Map<String, Object> testSend(Long id, String channelCode, String testMobile, Long operatorId);

    /** 文档 3.18.6 真实执行发送 */
    Map<String, Object> execute(Long id, String channelCode, Long operatorId);
}