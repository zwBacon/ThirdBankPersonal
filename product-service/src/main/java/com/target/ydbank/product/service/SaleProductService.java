package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.contract.dto.SaleProductDTO;
import com.target.ydbank.product.dto.SaleProductQueryDTO;
import com.target.ydbank.product.dto.SaleProductVO;

import java.util.List;

/**
 * 可售产品视图服务。
 * <p>
 * 依据《产品中心》11.9：只读展示已上架可售产品，按渠道与机构范围过滤，
 * 并向其他服务提供只读查询契约消费产品要素。
 */
public interface SaleProductService {

    /**
     * 可售产品分页查询，仅返回已上架产品。
     */
    Page<SaleProductVO> page(SaleProductQueryDTO query);

    /**
     * 可售产品详情，未上架产品返回不可售错误。
     */
    SaleProductVO detail(Long productId);

    /**
     * 对外只读契约：按渠道与机构查询可售产品要素。
     */
    List<SaleProductDTO> listForInternal(String channelCode, String orgCode);

    /**
     * 对外只读契约：按产品 ID 查询可售产品要素，未上架返回不可售错误。
     */
    SaleProductDTO getForInternal(Long productId);
}
