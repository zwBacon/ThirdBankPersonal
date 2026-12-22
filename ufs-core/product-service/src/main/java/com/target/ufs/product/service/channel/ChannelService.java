package com.target.ufs.product.service.channel;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.channel.*;
import com.target.ufs.product.dto.response.channel.ChannelMatrixVO;
import com.target.ufs.product.dto.response.channel.ChannelOverviewVO;
import com.target.ufs.product.dto.response.channel.ChannelStatisticsVO;
import com.target.ufs.product.entity.channel.AurumChannel;
import com.target.ufs.product.entity.channel.AurumProductChannelConfig;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.channel.AurumProductChannelWhitelist;


import java.util.List;

public interface ChannelService {
    Page<AurumChannel> page(Integer pageNum, Integer pageSize, String keyword, String channelType, String enabledFlag);
    Long create(ChannelSaveRequest request, Long operatorId);
    void update(Long id, ChannelSaveRequest request, Long operatorId);
    void delete(Long id);
    void publish(ChannelPublishRequest request, Long operatorId);
    List<AurumProductChannelPublish> listPublished(String channelCode);
    void saveConfig(ChannelConfigRequest request, Long operatorId);
    AurumProductChannelConfig getConfig(String channelCode);
    void saveWhitelist(ChannelWhitelistRequest request, Long operatorId);
    AurumProductChannelWhitelist getWhitelist(String channelCode);

    /** 文档 3.11.7 发布矩阵 */
    ChannelMatrixVO matrix(List<Long> productIds);
    /** 文档 3.11.8 发布总览 */
    ChannelOverviewVO overview(List<Long> productIds);


    // ==================== v2.3.0 新增 ====================

    /**
     * 批量查询产品的渠道发布统计（v2.3.0，{@code GET /channels/statistics}）。
     *
     * @param productIds 产品 ID 列表（空返回空列表）
     * @return 每个产品的 {published, total}
     */
    List<ChannelStatisticsVO> statistics(List<Long> productIds);

    /**
     * 查询单个产品的渠道发布详情（v2.3.0，{@code GET /channels/publish/product/{productId}}）。
     * <p>返回该产品已存在的所有发布记录（未发布的渠道不在结果中，前端默认显示 FALSE）。</p>
     */
    List<AurumProductChannelPublish> listByProduct(Long productId);

    /**
     * 批量发布/取消发布（v2.3.0，{@code POST /channels/publish/batch}）。
     *
     * @param request    {productId, channelCodes, publishFlag, displayTag?, pinnedFlag?}
     * @param operatorId 操作人
     */
    void batchPublish(ChannelBatchPublishReq request, Long operatorId);
}
