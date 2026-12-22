package com.target.ufs.product.service.holding;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.response.holding.HoldingDashboardVO;
import com.target.ufs.product.entity.holding.AurumCustomerHolding;


public interface CustomerHoldingService {
    Page<AurumCustomerHolding> page(Integer pageNum, Integer pageSize,
                                    Long customerId, Long productId, String holdingStatus,
                                    String expireDateStart, String expireDateEnd);
    /** 文档 3.22.2 */
    HoldingDashboardVO dashboard(Long productId);
}