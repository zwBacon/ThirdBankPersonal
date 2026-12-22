package com.target.ufs.product.service.expire;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.expire.ExpireRemindRequest;
import com.target.ufs.product.dto.request.expire.ExpireRenewRequest;
import com.target.ufs.product.dto.response.expire.ExpireCalendarVO;
import com.target.ufs.product.dto.response.expire.ExpireSummaryVO;
import com.target.ufs.product.entity.expire.AurumProductExpireRecord;


import java.util.Map;

public interface ProductExpireRecordService {
    Page<AurumProductExpireRecord> page(Integer pageNum, Integer pageSize,
                                        Long productId, String expireLevel, String handledFlag,
                                        String expireDateStart, String expireDateEnd,
                                        Integer minDaysLeft, Integer maxDaysLeft, String keyword);

    int generate(Integer daysAhead, Long operatorId);
    void handle(Long id, Long operatorId);
    void delete(Long id);

    /** 文档 3.15.2 */
    ExpireSummaryVO summary(Long productId);
    /** 文档 3.15.3 */
    ExpireCalendarVO calendar(Integer year, Integer month, Long productId);
    /** 文档 3.15.7 */
    Map<String, Object> remind(Long id, ExpireRemindRequest request, Long operatorId);
    /** 文档 3.15.8 */
    Long renew(Long id, ExpireRenewRequest request, Long operatorId);
}