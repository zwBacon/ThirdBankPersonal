package com.target.ufs.product.controller.reminder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.reminder.ReminderExecuteRequest;
import com.target.ufs.product.dto.request.reminder.ReminderRuleSaveRequest;
import com.target.ufs.product.dto.request.reminder.ReminderSendRequest;
import com.target.ufs.product.dto.request.reminder.ReminderTestSendRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.reminder.AurumProductReminderRule;
import com.target.ufs.product.service.reminder.ProductReminderRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/product-reminder-rules")
@RequiredArgsConstructor
public class ProductReminderRuleController {

    private final ProductReminderRuleService productReminderRuleService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductReminderRule>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String enabledFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productReminderRuleService.page(pageNum, pageSize, keyword, targetType, enabledFlag));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ReminderRuleSaveRequest request) {
        return Result.ok(IdVO.of(productReminderRuleService.create(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody ReminderRuleSaveRequest request) {
        productReminderRuleService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productReminderRuleService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/test-send")
    public Result<Map<String, Object>> testSend(@PathVariable Long id,
                                                @RequestBody(required = false) ReminderTestSendRequest request) {
        String channelCode = request == null ? null : request.getChannelCode();
        String testMobile = request == null ? null : request.getTestMobile();
        return Result.ok(productReminderRuleService.testSend(id, channelCode, testMobile, userContext.getOperatorId()));
    }

    @PostMapping("/{id}/execute")
    public Result<Map<String, Object>> execute(@PathVariable Long id,
                                               @RequestBody(required = false) ReminderExecuteRequest request) {
        String channelCode = request == null ? null : request.getChannelCode();
        return Result.ok(productReminderRuleService.execute(id, channelCode, userContext.getOperatorId()));
    }

    @PostMapping("/send")
    public Result<IdVO> send(@Valid @RequestBody ReminderSendRequest request) {
        return Result.ok(IdVO.of(productReminderRuleService.send(request, userContext.getOperatorId())));
    }
}
