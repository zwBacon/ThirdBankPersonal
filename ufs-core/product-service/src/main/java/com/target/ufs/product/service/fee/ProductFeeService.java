package com.target.ufs.product.service.fee;



import com.target.ufs.product.dto.request.fee.FeeSimulateRequest;
import com.target.ufs.product.dto.request.fee.ProductFeeSaveRequest;
import com.target.ufs.product.dto.response.fee.FeeSimulateResultVO;
import com.target.ufs.product.dto.response.fee.ProductFeeConfigVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;

import java.util.List;

public interface ProductFeeService {
    ProductFeeConfigVO getFeeConfig(Long productId);
    void saveFeeConfig(ProductFeeSaveRequest request, Long operatorId);
    void deleteFeeConfig(Long productId);
    FeeSimulateResultVO simulate(Long productId, FeeSimulateRequest request);
    List<AurumAuditLog> getFeeChangeLogs(Long productId);
}