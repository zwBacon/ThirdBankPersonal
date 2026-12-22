package com.target.ufs.product.service.stat;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.stat.SalesStatSaveRequest;
import com.target.ufs.product.dto.response.stat.SalesDashboardVO;
import com.target.ufs.product.entity.stat.AurumSalesDailyStat;


import java.util.Map;

public interface SalesStatService {
    Page<AurumSalesDailyStat> page(Integer pageNum, Integer pageSize,
                                   String statDate, Long productId, String channelCode);
    Map<String, String> summary(String statDate, Long productId, String channelCode);
    Long save(SalesStatSaveRequest request, Long operatorId);
    void delete(Long id);
    /** 文档 3.20.3 */
    SalesDashboardVO dashboard(String timeRange);
}