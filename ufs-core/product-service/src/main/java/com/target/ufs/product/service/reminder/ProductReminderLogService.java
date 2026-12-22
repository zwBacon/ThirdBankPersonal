package com.target.ufs.product.service.reminder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.entity.reminder.AurumProductReminderLog;


public interface ProductReminderLogService {

    Page<AurumProductReminderLog> page(Integer pageNum,
                                       Integer pageSize,
                                       Long ruleId,
                                       String sendStatus);
}