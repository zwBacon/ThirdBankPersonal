package com.target.ufs.product.service.impl.channel;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.dto.request.channel.ChannelBatchPublishReq;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.channel.ChannelConfigRequest;
import com.target.ufs.product.dto.request.channel.ChannelPublishRequest;
import com.target.ufs.product.dto.request.channel.ChannelSaveRequest;
import com.target.ufs.product.dto.request.channel.ChannelWhitelistRequest;
import com.target.ufs.product.dto.response.channel.ChannelMatrixVO;
import com.target.ufs.product.dto.response.channel.ChannelOverviewVO;
import com.target.ufs.product.dto.response.channel.ChannelStatisticsVO;
import com.target.ufs.product.entity.channel.AurumChannel;
import com.target.ufs.product.entity.channel.AurumProductChannelConfig;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.channel.AurumProductChannelWhitelist;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.channel.AurumChannelMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelConfigMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelWhitelistMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.channel.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    private final AurumChannelMapper channelMapper;
    private final AurumProductChannelPublishMapper publishMapper;
    private final com.target.ufs.product.service.product.ProductStateService channelStateService;
    private final AurumProductChannelConfigMapper configMapper;
    private final AurumProductChannelWhitelistMapper whitelistMapper;
    private final AurumProductMapper productMapper;
    private static final int BATCH_PUBLISH_MAX = 200;

    @Override
    public Page<AurumChannel> page(Integer pageNum, Integer pageSize, String keyword, String channelType, String enabledFlag) {
        Page<AurumChannel> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumChannel> wrapper = new LambdaQueryWrapper<>();

        wrapper.and(StringUtils.hasText(keyword), w -> w
                .like(AurumChannel::getChannelCode, keyword)
                .or()
                .like(AurumChannel::getChannelName, keyword))
            .eq(StringUtils.hasText(channelType), AurumChannel::getChannelType, channelType)
            .eq(StringUtils.hasText(enabledFlag), AurumChannel::getEnabledFlag, enabledFlag)
            .orderByAsc(AurumChannel::getSortOrder)
            .orderByDesc(AurumChannel::getCreatedAt);

        return channelMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ChannelSaveRequest request, Long operatorId) {
        checkChannelCodeUnique(request.getChannelCode(), null);

        String now = ProductDateRangeUtils.nowStr();
        AurumChannel channel = new AurumChannel();
        channel.setChannelCode(request.getChannelCode());
        channel.setChannelName(request.getChannelName());
        channel.setChannelType(request.getChannelType());
        channel.setChannelIcon(request.getChannelIcon());
        channel.setSortOrder(defaultIfBlank(request.getSortOrder(), "0"));
        channel.setEnabledFlag(defaultIfBlank(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
        channel.setCreatedBy(String.valueOf(operatorId));
        channel.setCreatedAt(now);
        channel.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);

        channelMapper.insert(channel);
        return channel.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ChannelSaveRequest request, Long operatorId) {
        AurumChannel channel = getChannelById(id);
        checkChannelCodeUnique(request.getChannelCode(), id);

        channel.setChannelCode(request.getChannelCode());
        channel.setChannelName(request.getChannelName());
        channel.setChannelType(request.getChannelType());
        channel.setChannelIcon(request.getChannelIcon());
        channel.setSortOrder(defaultIfBlank(request.getSortOrder(), "0"));
        channel.setEnabledFlag(defaultIfBlank(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
        channel.setUpdatedBy(String.valueOf(operatorId));
        channel.setUpdatedAt(ProductDateRangeUtils.nowStr());

        channelMapper.updateById(channel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumChannel channel = getChannelById(id);

        // S11: 存在已发布产品时禁止删除（对应文档 3.11.4 异常）
        Long publishedCount = publishMapper.selectCount(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getChannelCode, channel.getChannelCode())
                .eq(AurumProductChannelPublish::getPublishFlag, BoolStrEnum.TRUE.getCode()));
        if (publishedCount != null && publishedCount > 0) {
            throw new BizException(ErrorCodeEnum.CHANNEL_HAS_PUBLISHED);
        }

        channelMapper.deleteById(id);

        publishMapper.delete(new LambdaQueryWrapper<AurumProductChannelPublish>()
            .eq(AurumProductChannelPublish::getChannelCode, channel.getChannelCode()));

        configMapper.delete(new LambdaQueryWrapper<AurumProductChannelConfig>()
            .eq(AurumProductChannelConfig::getChannelCode, channel.getChannelCode()));

        whitelistMapper.delete(new LambdaQueryWrapper<AurumProductChannelWhitelist>()
            .eq(AurumProductChannelWhitelist::getChannelCode, channel.getChannelCode()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(ChannelPublishRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }

        AurumChannel channel = getChannelByCode(request.getChannelCode());
        if (!BoolStrEnum.TRUE.getCode().equals(channel.getEnabledFlag())) {
            throw new BizException(ErrorCodeEnum.CHANNEL_DISABLED);
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String productId = String.valueOf(request.getProductId());
        String publishFlag = defaultIfBlank(request.getPublishFlag(), BoolStrEnum.TRUE.getCode());
        String pinnedFlag = defaultIfBlank(request.getPinnedFlag(), BoolStrEnum.FALSE.getCode());

        List<AurumProductChannelPublish> existsList = publishMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getProductId, productId)
                .eq(AurumProductChannelPublish::getChannelCode, request.getChannelCode()));

        if (existsList.isEmpty()) {
            AurumProductChannelPublish publish = new AurumProductChannelPublish();
            publish.setProductId(productId);
            publish.setChannelCode(request.getChannelCode());
            publish.setPublishFlag(publishFlag);
            publish.setDisplayTag(request.getDisplayTag());
            publish.setPinnedFlag(pinnedFlag);
            if (BoolStrEnum.TRUE.getCode().equals(publishFlag)) {
                publish.setPublishAt(now);
            }
            publish.setCreatedBy(opId);
            publish.setCreatedAt(now);
            publish.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            publishMapper.insert(publish);
            channelStateService.recalcChannelStatus(request.getProductId());
            return;
        }

        AurumProductChannelPublish publish = existsList.get(0);
        publish.setPublishFlag(publishFlag);
        publish.setDisplayTag(request.getDisplayTag());
        publish.setPinnedFlag(pinnedFlag);
        if (BoolStrEnum.TRUE.getCode().equals(publishFlag)) {
            publish.setPublishAt(now);
        }
        publish.setUpdatedBy(opId);
        publish.setUpdatedAt(now);
        publishMapper.updateById(publish);
        channelStateService.recalcChannelStatus(request.getProductId());
    }

    @Override
    public List<AurumProductChannelPublish> listPublished(String channelCode) {
        return publishMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getChannelCode, channelCode)
                // C 档：BoolStrEnum.TRUE.getCode() 替换 "TRUE"
                .eq(AurumProductChannelPublish::getPublishFlag, BoolStrEnum.TRUE.getCode())
                .orderByDesc(AurumProductChannelPublish::getPinnedFlag)
                .orderByDesc(AurumProductChannelPublish::getPublishAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveConfig(ChannelConfigRequest request, Long operatorId) {
        getChannelByCode(request.getChannelCode());

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        List<AurumProductChannelConfig> existsList = configMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelConfig>()
                .eq(AurumProductChannelConfig::getChannelCode, request.getChannelCode()));

        if (existsList.isEmpty()) {
            AurumProductChannelConfig config = new AurumProductChannelConfig();
            config.setChannelCode(request.getChannelCode());
            config.setRecommendSlots(defaultIfBlank(request.getRecommendSlots(), "0"));
            config.setTagRules(request.getTagRules());
            config.setSortBy(request.getSortBy());
            config.setCreatedBy(opId);
            config.setCreatedAt(now);
            config.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            configMapper.insert(config);
            return;
        }

        AurumProductChannelConfig config = existsList.get(0);
        config.setRecommendSlots(defaultIfBlank(request.getRecommendSlots(), "0"));
        config.setTagRules(request.getTagRules());
        config.setSortBy(request.getSortBy());
        config.setUpdatedBy(opId);
        config.setUpdatedAt(now);
        configMapper.updateById(config);
    }

    @Override
    public AurumProductChannelConfig getConfig(String channelCode) {
        List<AurumProductChannelConfig> list = configMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelConfig>()
                .eq(AurumProductChannelConfig::getChannelCode, channelCode));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveWhitelist(ChannelWhitelistRequest request, Long operatorId) {
        getChannelByCode(request.getChannelCode());

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        List<AurumProductChannelWhitelist> existsList = whitelistMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelWhitelist>()
                .eq(AurumProductChannelWhitelist::getChannelCode, request.getChannelCode()));

        if (existsList.isEmpty()) {
            AurumProductChannelWhitelist whitelist = new AurumProductChannelWhitelist();
            whitelist.setChannelCode(request.getChannelCode());
            whitelist.setAllowedFlag(defaultIfBlank(request.getAllowedFlag(), BoolStrEnum.TRUE.getCode()));
            whitelist.setRequireVipFlag(defaultIfBlank(request.getRequireVipFlag(), BoolStrEnum.FALSE.getCode()));
            whitelist.setRegionLimit(request.getRegionLimit());
            whitelist.setCreatedBy(opId);
            whitelist.setCreatedAt(now);
            whitelist.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            whitelistMapper.insert(whitelist);
            return;
        }

        AurumProductChannelWhitelist whitelist = existsList.get(0);
        whitelist.setAllowedFlag(defaultIfBlank(request.getAllowedFlag(), BoolStrEnum.TRUE.getCode()));
        whitelist.setRequireVipFlag(defaultIfBlank(request.getRequireVipFlag(), BoolStrEnum.FALSE.getCode()));
        whitelist.setRegionLimit(request.getRegionLimit());
        whitelist.setUpdatedBy(opId);
        whitelist.setUpdatedAt(now);
        whitelistMapper.updateById(whitelist);
    }

    @Override
    public AurumProductChannelWhitelist getWhitelist(String channelCode) {
        List<AurumProductChannelWhitelist> list = whitelistMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelWhitelist>()
                .eq(AurumProductChannelWhitelist::getChannelCode, channelCode));
        return list.isEmpty() ? null : list.get(0);
    }

    private AurumChannel getChannelById(Long id) {
        AurumChannel channel = channelMapper.selectById(id);
        if (channel == null) {
            throw new BizException(ErrorCodeEnum.CHANNEL_NOT_EXIST);
        }
        return channel;
    }

    private AurumChannel getChannelByCode(String channelCode) {
        List<AurumChannel> list = channelMapper.selectList(
            new LambdaQueryWrapper<AurumChannel>()
                .eq(AurumChannel::getChannelCode, channelCode));
        if (list.isEmpty()) {
            throw new BizException(ErrorCodeEnum.CHANNEL_NOT_EXIST);
        }
        return list.get(0);
    }

    private void checkChannelCodeUnique(String channelCode, Long excludeId) {
        LambdaQueryWrapper<AurumChannel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AurumChannel::getChannelCode, channelCode);
        if (excludeId != null) {
            wrapper.ne(AurumChannel::getId, excludeId);
        }

        Long count = channelMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException(ErrorCodeEnum.CHANNEL_CODE_DUPLICATE);
        }
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    // ============ 文档 3.11.7 发布矩阵 ============
    @Override
    public ChannelMatrixVO matrix(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            throw new BizException(ErrorCodeEnum.CHANNEL_MATRIX_EMPTY);
        }
        if (productIds.size() > 100) throw new BizException(ErrorCodeEnum.CHANNEL_MATRIX_TOO_MANY);

        ChannelMatrixVO vo = new ChannelMatrixVO();

        // 1. 渠道列表（启用）
        List<AurumChannel> channels = channelMapper.selectList(
            new LambdaQueryWrapper<AurumChannel>()
                .eq(AurumChannel::getEnabledFlag, BoolStrEnum.TRUE.getCode())
                .orderByAsc(AurumChannel::getSortOrder));
        vo.setChannels(channels.stream().map(c -> {
            ChannelMatrixVO.Channel x = new ChannelMatrixVO.Channel();
            x.setChannelCode(c.getChannelCode());
            x.setChannelName(c.getChannelName());
            x.setChannelType(c.getChannelType());
            return x;
        }).toList());

        // 2. 产品列表
        List<String> pidStrs = productIds.stream().map(String::valueOf).toList();
        List<AurumProduct> products = productMapper.selectBatchIds(productIds);

        // 3. 一次性取发布记录
        List<AurumProductChannelPublish> publishes = publishMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .in(AurumProductChannelPublish::getProductId, pidStrs));
        Map<String, Map<String, AurumProductChannelPublish>> pubMap = new HashMap<>();
        for (AurumProductChannelPublish p : publishes) {
            pubMap.computeIfAbsent(p.getProductId(), k -> new HashMap<>())
                .put(p.getChannelCode(), p);
        }

        // 4. 组装 rows
        List<ChannelMatrixVO.Row> rows = new ArrayList<>();
        for (AurumProduct p : products) {
            ChannelMatrixVO.Row row = new ChannelMatrixVO.Row();
            row.setProductId(String.valueOf(p.getId()));
            row.setProductCode(p.getProductCode());
            row.setProductName(p.getProductName());

            Map<String, ChannelMatrixVO.Cell> cells = new HashMap<>();
            Map<String, AurumProductChannelPublish> perProduct =
                pubMap.getOrDefault(String.valueOf(p.getId()), Collections.emptyMap());
            for (AurumChannel c : channels) {
                ChannelMatrixVO.Cell cell = new ChannelMatrixVO.Cell();
                AurumProductChannelPublish pub = perProduct.get(c.getChannelCode());
                if (pub == null) {
                    cell.setPublishFlag(BoolStrEnum.FALSE.getCode());
                    cell.setDisplayTag("");
                    cell.setPinnedFlag(BoolStrEnum.FALSE.getCode());
                } else {
                    cell.setPublishFlag(pub.getPublishFlag());
                    cell.setDisplayTag(pub.getDisplayTag());
                    cell.setPinnedFlag(pub.getPinnedFlag());
                }
                cells.put(c.getChannelCode(), cell);
            }
            row.setCells(cells);
            rows.add(row);
        }
        vo.setRows(rows);
        return vo;
    }

    // ============ 文档 3.11.8 发布总览 ============
    @Override
    public ChannelOverviewVO overview(List<Long> productIds) {
        ChannelOverviewVO vo = new ChannelOverviewVO();

        List<AurumChannel> channels = channelMapper.selectList(
            new LambdaQueryWrapper<AurumChannel>()
                .eq(AurumChannel::getEnabledFlag, BoolStrEnum.TRUE.getCode()));

        List<String> pidStrs = (productIds == null || productIds.isEmpty())
            ? Collections.emptyList()
            : productIds.stream().map(String::valueOf).toList();

        long productCount = (productIds == null || productIds.isEmpty())
            ? productMapper.selectCount(new LambdaQueryWrapper<>())
            : productIds.size();

        List<AurumProductChannelPublish> publishes;
        if (pidStrs.isEmpty()) {
            publishes = publishMapper.selectList(new LambdaQueryWrapper<>());
        } else {
            publishes = publishMapper.selectList(
                new LambdaQueryWrapper<AurumProductChannelPublish>()
                    .in(AurumProductChannelPublish::getProductId, pidStrs));
        }

        long totalCells = productCount * channels.size();
        long totalOn = publishes.stream()
            .filter(p -> BoolStrEnum.TRUE.getCode().equals(p.getPublishFlag()))
            .count();

        vo.setTotalCells(String.valueOf(totalCells));
        vo.setTotalOn(String.valueOf(totalOn));
        vo.setOverallRatio(totalCells > 0
            ? BigDecimal.valueOf(totalOn)
            .divide(BigDecimal.valueOf(totalCells), 4, RoundingMode.HALF_UP)
            .toPlainString()
            : "0.0000");

        List<ChannelOverviewVO.ChannelStat> stats = new ArrayList<>();
        for (AurumChannel c : channels) {
            long onCnt = publishes.stream()
                .filter(p -> c.getChannelCode().equals(p.getChannelCode())
                    && BoolStrEnum.TRUE.getCode().equals(p.getPublishFlag()))
                .count();
            ChannelOverviewVO.ChannelStat s = new ChannelOverviewVO.ChannelStat();
            s.setChannelCode(c.getChannelCode());
            s.setChannelName(c.getChannelName());
            s.setOnCount(String.valueOf(onCnt));
            s.setTotal(String.valueOf(productCount));
            s.setRatio(productCount > 0
                ? BigDecimal.valueOf(onCnt)
                .divide(BigDecimal.valueOf(productCount), 4, RoundingMode.HALF_UP)
                .toPlainString()
                : "0.0000");
            stats.add(s);
        }
        vo.setChannelStats(stats);
        return vo;
    }


    // ==================== v2.3.0 新增 ====================


    @Override
    public List<ChannelStatisticsVO> statistics(List<Long> productIds) {
        if (CollectionUtils.isEmpty(productIds)) {
            return Collections.emptyList();
        }

        // 1. total = 启用渠道数
        Long total = channelMapper.selectCount(
            new LambdaQueryWrapper<AurumChannel>()
                .eq(AurumChannel::getEnabledFlag, BoolStrEnum.TRUE.getCode()));
        long totalCount = total == null ? 0L : total;

        // 2. published = 每个产品在 publish_flag='TRUE' 的记录数
        List<String> pids = productIds.stream().map(String::valueOf).toList();
        QueryWrapper<AurumProductChannelPublish> qw = new QueryWrapper<>();
        qw.select("product_id", "COUNT(*) AS cnt")
            .in("product_id", pids)
            .eq("publish_flag", BoolStrEnum.TRUE.getCode())
            .eq("deleted_flag", ProductConstants.LOGIC_NOT_DELETED_STR)
            .groupBy("product_id");
        List<Map<String, Object>> rows = publishMapper.selectMaps(qw);

        Map<String, Long> publishedMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object pid = row.get("product_id");
            Object cnt = row.get("cnt");
            long c = (cnt instanceof Number) ? ((Number) cnt).longValue() : 0L;
            publishedMap.merge(pid == null ? "" : String.valueOf(pid), c, Long::sum);
        }

        // 3. 组装（顺序与入参一致）
        List<ChannelStatisticsVO> result = new ArrayList<>(productIds.size());
        for (Long pid : productIds) {
            ChannelStatisticsVO vo = new ChannelStatisticsVO();
            vo.setProductId(String.valueOf(pid));
            vo.setPublished(publishedMap.getOrDefault(String.valueOf(pid), 0L));
            vo.setTotal(totalCount);
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<AurumProductChannelPublish> listByProduct(Long productId) {
        if (productId == null) return Collections.emptyList();
        return publishMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getProductId, String.valueOf(productId))
                .orderByDesc(AurumProductChannelPublish::getPinnedFlag)
                .orderByDesc(AurumProductChannelPublish::getPublishAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchPublish(ChannelBatchPublishReq req, Long operatorId) {
        // 1. 上限校验（D4：≤ 200）
        if (req.getChannelCodes().size() > BATCH_PUBLISH_MAX) {
            throw new BizException(ErrorCodeEnum.CHANNEL_MATRIX_TOO_MANY);
        }

        // 2. 产品校验
        Long productIdL = parseProductId(req.getProductId());
        AurumProduct product = productMapper.selectById(productIdL);
        if (product == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }

        // 3. 渠道校验（存在 + 启用）
        List<String> codes = req.getChannelCodes().stream()
            .filter(StringUtils::hasText).distinct().toList();
        if (codes.isEmpty()) return;

        List<AurumChannel> channels = channelMapper.selectList(
            new LambdaQueryWrapper<AurumChannel>()
                .in(AurumChannel::getChannelCode, codes));
        Map<String, AurumChannel> channelMap = channels.stream()
            .collect(Collectors.toMap(AurumChannel::getChannelCode, x -> x, (a, b) -> a));
        for (String code : codes) {
            AurumChannel c = channelMap.get(code);
            if (c == null) throw new BizException(ErrorCodeEnum.CHANNEL_NOT_EXIST);
            if (!BoolStrEnum.TRUE.getCode().equals(c.getEnabledFlag())) {
                throw new BizException(ErrorCodeEnum.CHANNEL_DISABLED);
            }
        }

        // 4. 逐条 upsert（与 publish 单条逻辑一致）
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String pid = String.valueOf(productIdL);

        // 4.1 一次性查已有记录（避免 N 次 select）
        List<AurumProductChannelPublish> existing = publishMapper.selectList(
            new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getProductId, pid)
                .in(AurumProductChannelPublish::getChannelCode, codes));
        Map<String, AurumProductChannelPublish> existingMap = new HashMap<>();
        for (AurumProductChannelPublish e : existing) {
            existingMap.put(e.getChannelCode(), e);
        }

        // 4.2 逐条处理
        for (String code : codes) {
            AurumProductChannelPublish row = existingMap.get(code);
            if (row == null) {
                AurumProductChannelPublish newRow = new AurumProductChannelPublish();
                newRow.setProductId(pid);
                newRow.setChannelCode(code);
                newRow.setPublishFlag(req.getPublishFlag());
                newRow.setDisplayTag(req.getDisplayTag());
                newRow.setPinnedFlag(req.getPinnedFlag() == null
                    ? BoolStrEnum.FALSE.getCode() : req.getPinnedFlag());
                if (BoolStrEnum.TRUE.getCode().equals(req.getPublishFlag())) {
                    newRow.setPublishAt(now);
                }
                newRow.setCreatedBy(opId);
                newRow.setCreatedAt(now);
                newRow.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                publishMapper.insert(newRow);
            } else {
                row.setPublishFlag(req.getPublishFlag());
                if (req.getDisplayTag() != null) row.setDisplayTag(req.getDisplayTag());
                if (req.getPinnedFlag() != null) row.setPinnedFlag(req.getPinnedFlag());
                if (BoolStrEnum.TRUE.getCode().equals(req.getPublishFlag())) {
                    row.setPublishAt(now);
                }
                row.setUpdatedBy(opId);
                row.setUpdatedAt(now);
                publishMapper.updateById(row);
            }
        }
    }

    /**
     * productId 字符串 → Long（非法抛 P4001）
     */
    private Long parseProductId(String raw) {
        try {
            return Long.valueOf(raw.trim());
        } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        }
    }

}
