package com.target.ufs.product.service.stat;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.stat.ProfitStatSaveRequest;
import com.target.ufs.product.dto.response.stat.ProfitDashboardVO;
import com.target.ufs.product.entity.stat.AurumProfitStat;


public interface ProfitStatService {
    Page<AurumProfitStat> page(Integer pageNum, Integer pageSize, String statDate, Long productId);
    Long save(ProfitStatSaveRequest request, Long operatorId);
    void delete(Long id);
    /** 文档 3.21.2 */
    ProfitDashboardVO dashboard(String timeRange);
}