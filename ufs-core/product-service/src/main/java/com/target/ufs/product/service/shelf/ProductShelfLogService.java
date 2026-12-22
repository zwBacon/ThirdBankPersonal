package com.target.ufs.product.service.shelf;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.entity.shelf.AurumProductShelfLog;


import java.util.Map;

public interface ProductShelfLogService {
    void log(AurumProductShelf shelf, String status, String ipAddress, Long operatorId);

    /** 文档 3.13.1 完整筛选 */
    Page<AurumProductShelfLog> page(Integer pageNum, Integer pageSize,
                                    Long productId, String actionType, String operatorId,
                                    String executedAtStart, String executedAtEnd);

    /** 文档 3.13.2 动作计数 */
    Map<String, Long> actionCount(Long productId);
}