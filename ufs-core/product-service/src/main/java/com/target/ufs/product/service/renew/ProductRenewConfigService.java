package com.target.ufs.product.service.renew;


import com.target.ufs.product.dto.request.renew.RenewConfigSaveRequest;
import com.target.ufs.product.entity.renew.AurumProductRenewConfig;

public interface ProductRenewConfigService {

    AurumProductRenewConfig getByProduct(Long productId);

    void save(RenewConfigSaveRequest request, Long operatorId);

    void deleteByProduct(Long productId);
}