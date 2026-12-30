package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.ChannelConfigDTO;
import com.target.ydbank.product.dto.ChannelPublishDTO;
import com.target.ydbank.product.dto.ProductChannelVO;
import com.target.ydbank.product.dto.SaleOrgSaveDTO;
import com.target.ydbank.product.dto.SaleOrgVO;
import com.target.ydbank.product.dto.ShelfPlanCreateDTO;
import com.target.ydbank.product.dto.ShelfPlanVO;
import com.target.ydbank.product.dto.ShelfRecordQueryDTO;
import com.target.ydbank.product.dto.ShelfRecordVO;
import com.target.ydbank.product.dto.ShelfStatusVO;

import java.util.List;

/**
 * 上下架管理服务。
 * <p>
 * 依据《产品中心》11.8 与《附录 C》R-033~R-035：仅发行审批通过的产品可上架，
 * 上架前校验渠道配置、可售机构与发行日期；下架后不可再售、存量持有不受影响；
 * 上下架操作携带幂等键并使用状态条件更新，全程审计。
 */
public interface ShelfService {

    /**
     * 上架：校验发行审批状态、渠道发布、可售机构与发行日期后条件更新上架状态。
     */
    void shelf(Long productId, String idempotentKey);

    /**
     * 下架：条件更新上下架状态并把已发布渠道置为已下线，存量持有不受影响。
     */
    void unshelf(Long productId, String idempotentKey);

    /**
     * 上下架状态查询：产品状态、渠道发布、可售机构与待执行计划。
     */
    ShelfStatusVO status(Long productId);

    /**
     * 上下架操作记录分页查询。
     */
    Page<ShelfRecordVO> records(ShelfRecordQueryDTO query);

    /**
     * 查询产品的定时上下架计划。
     */
    List<ShelfPlanVO> plans(Long productId);

    /**
     * 创建定时上下架计划。
     */
    Long schedule(Long productId, ShelfPlanCreateDTO dto, String idempotentKey);

    /**
     * 取消待执行的定时计划。
     */
    void cancelPlan(Long planId, String idempotentKey);

    /**
     * 执行到期的定时计划，由调度平台触发。
     *
     * @return 本次成功执行的计划数
     */
    int executeDuePlans();

    /**
     * 查询产品销售渠道与发布状态。
     */
    List<ProductChannelVO> channels(Long productId);

    /**
     * 配置产品销售渠道（新增或更新渠道名称），不影响已有发布状态。
     */
    void saveChannels(Long productId, List<ChannelConfigDTO> channels, String idempotentKey);

    /**
     * 渠道发布：把指定渠道置为已发布。
     */
    void publishChannels(Long productId, ChannelPublishDTO dto, String idempotentKey);

    /**
     * 渠道下线：把指定已发布渠道置为已下线。
     */
    void offlineChannels(Long productId, ChannelPublishDTO dto, String idempotentKey);

    /**
     * 查询产品可售机构。
     */
    List<SaleOrgVO> saleOrgs(Long productId);

    /**
     * 保存产品可售机构，整体替换。
     */
    void saveSaleOrgs(Long productId, List<SaleOrgSaveDTO> orgs, String idempotentKey);
}
