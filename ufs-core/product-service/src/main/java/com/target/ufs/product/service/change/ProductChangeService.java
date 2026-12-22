package com.target.ufs.product.service.change;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.change.ChangeSaveRequest;
import com.target.ufs.product.dto.response.change.ChangeDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.entity.change.AurumProductChange;

import java.util.Map;

public interface ProductChangeService {

    Page<AurumProductChange> page(Integer pageNum, Integer pageSize,
                                  Long productId, String status, String applyStatus, String keyword);

    ChangeDetailVO detail(Long id);

    Long create(ChangeSaveRequest request, Long operatorId);

    void update(Long id, ChangeSaveRequest request, Long operatorId);

    void delete(Long id);

    /** M8：返回 instanceId + instanceCode */
    SubmitResultVO submit(Long id, Long flowId, Long operatorId);

    /** M8：返回 versionId */
    Long apply(Long id, Long operatorId);

    /** 文档 3.23.8 */
    Map<String, Long> statusCount(Long productId, String keyword);
}