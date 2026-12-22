package com.target.ufs.product.controller.dashboard;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.dashboard.AvailableProductVO;
import com.target.ufs.product.entity.catalog.AurumProductCatalog;
import com.target.ufs.product.entity.channel.AurumChannel;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.catalog.AurumProductCatalogMapper;
import com.target.ufs.product.mapper.channel.AurumChannelMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.catalog.ProductCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 可售产品货架（BACKEND_V2 §4.8）。 */
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardShelfViewController {

    private final AurumProductMapper productMapper;
    private final AurumProductChannelPublishMapper channelPublishMapper;
    private final AurumChannelMapper channelMapper;
    private final AurumProductCatalogMapper catalogMapper;
    private final ProductCatalogService productCatalogService;
    private final ProductBizProperties bizProps;

    @GetMapping("/shelf-view")
    public Result<Page<AvailableProductVO>> shelfView(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String catalogCode,
            @RequestParam(required = false) String customerSegment,
            @RequestParam(required = false) String channelCode,
            @RequestParam(required = false) String lifecycleStage) {
        int size = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;

        Set<String> catalogIds = null;
        if (StringUtils.hasText(catalogCode)) {
            AurumProductCatalog catalog = catalogMapper.selectOne(new LambdaQueryWrapper<AurumProductCatalog>()
                    .eq(AurumProductCatalog::getCatalogCode, catalogCode)
                    .last("LIMIT 1"));
            if (catalog == null) return Result.ok(emptyPage(pageNum, size));
            catalogIds = productCatalogService.selfAndDescendantIds(String.valueOf(catalog.getId()));
        }

        String stage = StringUtils.hasText(lifecycleStage)
                ? lifecycleStage : LifecycleStageEnum.ON_SALE.getCode();
        List<AurumProduct> products = productMapper.selectList(new LambdaQueryWrapper<AurumProduct>()
                .eq(AurumProduct::getLifecycleStage, stage)
                .eq(AurumProduct::getApprovalStatus, ApprovalStatusEnum.APPROVED.getCode())
                .eq(StringUtils.hasText(customerSegment), AurumProduct::getCustomerSegment, customerSegment)
                .in(catalogIds != null, AurumProduct::getProductCatalogId, catalogIds)
                .orderByDesc(AurumProduct::getUpdatedAt));
        if (products.isEmpty()) return Result.ok(emptyPage(pageNum, size));

        Map<String, AurumProduct> productMap = products.stream()
                .collect(Collectors.toMap(p -> String.valueOf(p.getId()), Function.identity(), (a, b) -> a));
        List<AurumProductChannelPublish> publishes = channelPublishMapper.selectList(
                new LambdaQueryWrapper<AurumProductChannelPublish>()
                        .in(AurumProductChannelPublish::getProductId, productMap.keySet())
                        .eq(AurumProductChannelPublish::getPublishFlag, BoolStrEnum.TRUE.getCode())
                        .eq(StringUtils.hasText(channelCode), AurumProductChannelPublish::getChannelCode, channelCode));
        if (publishes.isEmpty()) return Result.ok(emptyPage(pageNum, size));

        Map<String, List<AurumProductChannelPublish>> publishByProduct = publishes.stream()
                .collect(Collectors.groupingBy(AurumProductChannelPublish::getProductId));
        Set<String> channelCodes = publishes.stream()
                .map(AurumProductChannelPublish::getChannelCode)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        Map<String, String> channelNames = channelCodes.isEmpty() ? Map.of()
                : channelMapper.selectList(new LambdaQueryWrapper<AurumChannel>()
                        .in(AurumChannel::getChannelCode, channelCodes))
                .stream()
                .collect(Collectors.toMap(AurumChannel::getChannelCode,
                        c -> c.getChannelName() == null ? c.getChannelCode() : c.getChannelName(),
                        (a, b) -> a));
        Set<String> catalogIdsOfResult = products.stream()
                .map(AurumProduct::getProductCatalogId)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        Map<String, String> catalogNames = productCatalogService.pathNames(catalogIdsOfResult);

        // 按产品顺序 + 渠道展开为多行
        List<AvailableProductVO> rows = new ArrayList<>();
        for (AurumProduct p : products) {
            Set<String> seenChannels = new java.util.HashSet<>();
            for (AurumProductChannelPublish pub
                    : publishByProduct.getOrDefault(String.valueOf(p.getId()), List.of())) {
                if (!seenChannels.add(pub.getChannelCode())) continue;
                AvailableProductVO vo = new AvailableProductVO();
                vo.setProductId(String.valueOf(p.getId()));
                vo.setProductCode(p.getProductCode());
                vo.setProductName(p.getProductName());
                vo.setCatalogName(catalogNames.get(p.getProductCatalogId()));
                vo.setCustomerSegment(p.getCustomerSegment());
                vo.setRiskLevel(p.getRiskLevel());
                vo.setLifecycleStage(p.getLifecycleStage());
                vo.setChannelCode(pub.getChannelCode());
                vo.setChannelName(channelNames.getOrDefault(pub.getChannelCode(), pub.getChannelCode()));
                vo.setPublishFlag(pub.getPublishFlag());
                rows.add(vo);
            }
        }

        Page<AvailableProductVO> page = new Page<>(pageNum, size, rows.size());
        int from = Math.min((pageNum - 1) * size, rows.size());
        int to = Math.min(from + size, rows.size());
        page.setRecords(rows.subList(from, to));
        return Result.ok(page);
    }

    private Page<AvailableProductVO> emptyPage(Integer pageNum, int pageSize) {
        return new Page<>(pageNum, pageSize, 0);
    }
}
