package com.target.ufs.product.service.shelf;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.shelf.ShelfCreateRequest;
import com.target.ufs.product.entity.shelf.AurumProductShelf;


import java.util.List;
import java.util.Map;

public interface ProductShelfService {

    Page<AurumProductShelf> page(Integer pageNum, Integer pageSize,
                                 Long productId, String actionType, String executeStatus);

    Long create(ShelfCreateRequest request, Long operatorId);

    void execute(Long id, Long operatorId, String ipAddress);

    void delete(Long id);

    /** 文档 3.12.5 批量执行 */
    Map<String, Object> batchExecute(List<Long> ids, Long operatorId, String ipAddress);

    /** 文档 3.12.6 状态计数 */
    Map<String, Long> statusCount(Long productId, String actionType);
}