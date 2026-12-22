package com.target.ufs.product.service.impl.rate;

import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.entity.rate.AurumProductRateChangeLog;
import com.target.ufs.product.mapper.rate.AurumProductRateChangeLogMapper;
import com.target.ufs.product.service.rate.ProductRateChangeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductRateChangeLogServiceImpl implements ProductRateChangeLogService {

    private final AurumProductRateChangeLogMapper rateChangeLogMapper;

    @Override
    public void log(Long productId, String changeType, String changeField,
                    String changeDesc, String oldValue, String newValue, Long operatorId) {
        AurumProductRateChangeLog logEntity = new AurumProductRateChangeLog();
        logEntity.setProductId(String.valueOf(productId));
        logEntity.setChangeType(changeType);
        logEntity.setChangeField(changeField);
        logEntity.setChangeDesc(changeDesc);
        logEntity.setOldValue(oldValue);
        logEntity.setNewValue(newValue);
        logEntity.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        logEntity.setCreatedBy(String.valueOf(operatorId));
        logEntity.setCreatedAt(ProductDateRangeUtils.nowStr());
        logEntity.setDeletedFlag("0");
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);

        rateChangeLogMapper.insert(logEntity);
    }

    @Override
    public List<AurumProductRateChangeLog> listByProduct(Long productId) {
        return rateChangeLogMapper.selectList(
                new LambdaQueryWrapper<AurumProductRateChangeLog>()
                        .eq(AurumProductRateChangeLog::getProductId, String.valueOf(productId))
                        .orderByDesc(AurumProductRateChangeLog::getCreatedAt));
    }
}
