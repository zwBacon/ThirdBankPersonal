package com.target.ufs.product.service.renew;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.renew.RenewExecuteRequest;
import com.target.ufs.product.entity.renew.AurumProductRenewRecord;


public interface ProductRenewRecordService {

    Page<AurumProductRenewRecord> page(Integer pageNum,
                                       Integer pageSize,
                                       Long productId,
                                       String renewStatus,
                                       String renewType,
                                       String renewDate);

    Long execute(RenewExecuteRequest request, Long operatorId);

    void cancel(Long id, Long operatorId);
}