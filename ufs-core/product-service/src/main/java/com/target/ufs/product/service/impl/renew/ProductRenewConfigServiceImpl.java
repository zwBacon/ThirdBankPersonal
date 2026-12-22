package com.target.ufs.product.service.impl.renew;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.RenewRateTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.renew.RenewConfigSaveRequest;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.renew.AurumProductRenewConfig;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.renew.AurumProductRenewConfigMapper;
import com.target.ufs.product.service.renew.ProductRenewConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductRenewConfigServiceImpl implements ProductRenewConfigService {

    private final AurumProductRenewConfigMapper renewConfigMapper;
    private final AurumProductMapper productMapper;

    @Override
    public AurumProductRenewConfig getByProduct(Long productId) {
        List<AurumProductRenewConfig> list = renewConfigMapper.selectList(
                new LambdaQueryWrapper<AurumProductRenewConfig>()
                        .eq(AurumProductRenewConfig::getProductId, String.valueOf(productId)));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(RenewConfigSaveRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String productId = request.getProductId().toString();

        List<AurumProductRenewConfig> existsList = renewConfigMapper.selectList(
                new LambdaQueryWrapper<AurumProductRenewConfig>()
                        .eq(AurumProductRenewConfig::getProductId, productId));

        if (existsList.isEmpty()) {
            AurumProductRenewConfig config = new AurumProductRenewConfig();
            config.setProductId(productId);
            config.setAutoRenewFlag(defaultIfBlank(request.getAutoRenewFlag(), BoolStrEnum.FALSE.getCode()));
            config.setRenewTermValue(request.getRenewTermValue());
            config.setRenewTermUnit(request.getRenewTermUnit());
            // C 档：RenewRateTypeEnum.SAME.getCode()
            config.setRenewRateType(defaultIfBlank(request.getRenewRateType(), RenewRateTypeEnum.SAME.getCode()));
            config.setRenewCustomRate(request.getRenewCustomRate());
            config.setNotifyBeforeDays(defaultIfBlank(request.getNotifyBeforeDays(), "0"));
            config.setEnabledFlag(defaultIfBlank(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
            config.setCreatedBy(opId);
            config.setCreatedAt(now);
            config.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            config.setVersion(ProductConstants.INITIAL_VERSION);
            renewConfigMapper.insert(config);
            return;
        }

        AurumProductRenewConfig config = existsList.get(0);
        config.setAutoRenewFlag(defaultIfBlank(request.getAutoRenewFlag(), BoolStrEnum.FALSE.getCode()));
        config.setRenewTermValue(request.getRenewTermValue());
        config.setRenewTermUnit(request.getRenewTermUnit());
        // C 档：RenewRateTypeEnum.SAME.getCode()
        config.setRenewRateType(defaultIfBlank(request.getRenewRateType(), RenewRateTypeEnum.SAME.getCode()));
        config.setRenewCustomRate(request.getRenewCustomRate());
        config.setNotifyBeforeDays(defaultIfBlank(request.getNotifyBeforeDays(), "0"));
        config.setEnabledFlag(defaultIfBlank(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
        config.setUpdatedBy(opId);
        config.setUpdatedAt(now);
        renewConfigMapper.updateById(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByProduct(Long productId) {
        renewConfigMapper.delete(new LambdaQueryWrapper<AurumProductRenewConfig>()
                .eq(AurumProductRenewConfig::getProductId, String.valueOf(productId)));
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
