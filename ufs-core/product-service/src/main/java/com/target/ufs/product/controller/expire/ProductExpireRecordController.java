package com.target.ufs.product.controller.expire;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.expire.ExpireGenerateRequest;
import com.target.ufs.product.dto.request.expire.ExpireRemindRequest;
import com.target.ufs.product.dto.request.expire.ExpireRenewRequest;
import com.target.ufs.product.dto.response.common.CountVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.expire.ExpireCalendarVO;
import com.target.ufs.product.dto.response.expire.ExpireSummaryVO;
import com.target.ufs.product.entity.expire.AurumProductExpireRecord;
import com.target.ufs.product.service.expire.ProductExpireRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/product-expire-records")
@RequiredArgsConstructor
public class ProductExpireRecordController {

    private final ProductExpireRecordService productExpireRecordService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductExpireRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String expireLevel,
            @RequestParam(required = false) String handledFlag,
            @RequestParam(required = false) String expireDateStart,
            @RequestParam(required = false) String expireDateEnd,
            @RequestParam(required = false) Integer minDaysLeft,
            @RequestParam(required = false) Integer maxDaysLeft,
            @RequestParam(required = false) String keyword) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productExpireRecordService.page(pageNum, pageSize, productId, expireLevel,
                handledFlag, expireDateStart, expireDateEnd, minDaysLeft, maxDaysLeft, keyword));
    }

    @GetMapping("/summary")
    public Result<ExpireSummaryVO> summary(@RequestParam(required = false) Long productId) {
        return Result.ok(productExpireRecordService.summary(productId));
    }

    @GetMapping("/calendar")
    public Result<ExpireCalendarVO> calendar(
            @RequestParam Integer year,
            @RequestParam Integer month,
            @RequestParam(required = false) Long productId) {
        return Result.ok(productExpireRecordService.calendar(year, month, productId));
    }

    @PostMapping("/generate")
    public Result<CountVO> generate(@RequestBody(required = false) ExpireGenerateRequest request) {
        Integer daysAhead = request == null ? null : request.getDaysAhead();
        return Result.ok(CountVO.of(productExpireRecordService.generate(daysAhead, userContext.getOperatorId())));
    }

    @PostMapping("/{id}/handle")
    public Result<Boolean> handle(@PathVariable Long id) {
        productExpireRecordService.handle(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/remind")
    public Result<Map<String, Object>> remind(@PathVariable Long id,
                                              @RequestBody ExpireRemindRequest request) {
        return Result.ok(productExpireRecordService.remind(id, request, userContext.getOperatorId()));
    }

    @PostMapping("/{id}/renew")
    public Result<IdVO> renew(@PathVariable Long id, @RequestBody ExpireRenewRequest request) {
        return Result.ok(IdVO.of(productExpireRecordService.renew(id, request, userContext.getOperatorId())));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productExpireRecordService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
