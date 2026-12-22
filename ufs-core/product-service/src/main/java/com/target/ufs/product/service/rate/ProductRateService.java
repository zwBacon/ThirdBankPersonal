package com.target.ufs.product.service.rate;


import com.target.ufs.product.dto.request.rate.ProductRateSaveRequest;
import com.target.ufs.product.dto.request.rate.RateSimulateRequest;
import com.target.ufs.product.dto.response.rate.ProductRateDetailVO;
import com.target.ufs.product.dto.response.rate.RateSimulateResultVO;

public interface ProductRateService {
    ProductRateDetailVO getByProduct(Long productId);
    void saveRateConfig(ProductRateSaveRequest request, Long operatorId);
    RateSimulateResultVO simulate(Long productId, RateSimulateRequest request);
}