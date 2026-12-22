package com.target.ufs.product.dto.response.rate;

import com.target.ufs.product.entity.rate.AurumProductRateConfig;
import com.target.ufs.product.entity.rate.AurumProductRateStrategy;
import com.target.ufs.product.entity.rate.AurumProductRateTier;
import lombok.Data;
import java.util.List;

@Data
public class ProductRateDetailVO {
    private Long productId;
    private AurumProductRateConfig rateConfig;
    private List<AurumProductRateTier> tiers;
    private List<AurumProductRateStrategy> strategies;
}