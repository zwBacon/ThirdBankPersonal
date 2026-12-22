package com.target.ufs.product.controller.reminder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.entity.reminder.AurumProductReminderLog;
import com.target.ufs.product.service.reminder.ProductReminderLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-reminder-logs")
@RequiredArgsConstructor
public class ProductReminderLogController {

    private final ProductReminderLogService productReminderLogService;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductReminderLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long ruleId,
            @RequestParam(required = false) String sendStatus) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productReminderLogService.page(pageNum, pageSize, ruleId, sendStatus));
    }
}
