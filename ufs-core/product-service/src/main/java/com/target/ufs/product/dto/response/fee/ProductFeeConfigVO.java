package com.target.ufs.product.dto.response.fee;

import com.target.ufs.product.entity.fee.AurumProductFeeCap;
import com.target.ufs.product.entity.fee.AurumProductFeeItem;
import com.target.ufs.product.entity.fee.AurumProductFeeWaiver;
import lombok.Data;

import java.util.List;

@Data
public class ProductFeeConfigVO {
    private Long productId;
    private List<AurumProductFeeItem> items;
    private List<AurumProductFeeWaiver> waivers;
    private AurumProductFeeCap cap;
}