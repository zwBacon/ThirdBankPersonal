package com.target.ufs.product.service.rate;



import com.target.ufs.product.entity.rate.AurumProductRateChangeLog;

import java.util.List;

public interface ProductRateChangeLogService {

    void log(Long productId,
             String changeType,
             String changeField,
             String changeDesc,
             String oldValue,
             String newValue,
             Long operatorId);

    List<AurumProductRateChangeLog> listByProduct(Long productId);
}