package com.target.ufs.product.controller.channel;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.annotation.Idempotent;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.channel.*;
import com.target.ufs.product.dto.response.channel.ChannelMatrixVO;
import com.target.ufs.product.dto.response.channel.ChannelOverviewVO;
import com.target.ufs.product.dto.response.channel.ChannelStatisticsVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.channel.AurumChannel;
import com.target.ufs.product.entity.channel.AurumProductChannelConfig;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.channel.AurumProductChannelWhitelist;
import com.target.ufs.product.service.channel.ChannelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/channels")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumChannel>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String channelType,
            @RequestParam(required = false) String enabledFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(channelService.page(pageNum, pageSize, keyword, channelType, enabledFlag));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ChannelSaveRequest request) {
        return Result.ok(IdVO.of(channelService.create(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody ChannelSaveRequest request) {
        channelService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        channelService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/publish")
    public Result<Boolean> publish(@Valid @RequestBody ChannelPublishRequest request) {
        channelService.publish(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/publish/{channelCode}")
    public Result<List<AurumProductChannelPublish>> listPublished(@PathVariable String channelCode) {
        return Result.ok(channelService.listPublished(channelCode));
    }

    @GetMapping("/publish/matrix")
    public Result<ChannelMatrixVO> matrix(@RequestParam(required = false) String productIds) {
        return Result.ok(channelService.matrix(parseIds(productIds)));
    }

    @GetMapping("/publish/overview")
    public Result<ChannelOverviewVO> overview(@RequestParam(required = false) String productIds) {
        return Result.ok(channelService.overview(parseIds(productIds)));
    }

    @PostMapping("/config")
    public Result<Boolean> saveConfig(@Valid @RequestBody ChannelConfigRequest request) {
        channelService.saveConfig(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/config/{channelCode}")
    public Result<AurumProductChannelConfig> getConfig(@PathVariable String channelCode) {
        return Result.ok(channelService.getConfig(channelCode));
    }

    @PostMapping("/whitelist")
    public Result<Boolean> saveWhitelist(@Valid @RequestBody ChannelWhitelistRequest request) {
        channelService.saveWhitelist(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/whitelist/{channelCode}")
    public Result<AurumProductChannelWhitelist> getWhitelist(@PathVariable String channelCode) {
        return Result.ok(channelService.getWhitelist(channelCode));
    }


    // ==================== v2.3.0 新增 ====================

    /**
     * 批量查询产品的渠道发布统计（v2.3.0）。
     * <p>{@code GET /channels/statistics?productIds=p1,p2,p3}</p>
     */
    @GetMapping("/statistics")
    public Result<List<ChannelStatisticsVO>> statistics(@RequestParam(required = false) String productIds) {
        return Result.ok(channelService.statistics(parseIds(productIds)));
    }

    /**
     * 查询单个产品的渠道发布详情（v2.3.0）。
     * <p>{@code GET /channels/publish/product/{productId}}</p>
     */
    @GetMapping("/publish/product/{productId}")
    public Result<List<AurumProductChannelPublish>> listByProduct(@PathVariable Long productId) {
        return Result.ok(channelService.listByProduct(productId));
    }

    /**
     * 批量发布/取消发布（v2.3.0）。
     * <p>{@code POST /channels/publish/batch}</p>
     * <p>幂等：AOP 层 {@code @Idempotent}（前端需带 {@code Idempotency-Key}）</p>
     */
    @PostMapping("/publish/batch")
    @Idempotent
    public Result<Boolean> batchPublish(@Valid @RequestBody ChannelBatchPublishReq request) {
        channelService.batchPublish(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    private List<Long> parseIds(String productIds) {
        if (productIds == null || productIds.isBlank()) return Collections.emptyList();
        try {
            return Arrays.stream(productIds.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(Long::valueOf).collect(Collectors.toList());
        } catch (NumberFormatException e) {
            throw new com.target.ufs.common.core.exception.BizException(
                    com.target.ufs.product.common.enums.ErrorCodeEnum.PRODUCT_ID_LIST_FORMAT_INVALID);
        }
    }
}
