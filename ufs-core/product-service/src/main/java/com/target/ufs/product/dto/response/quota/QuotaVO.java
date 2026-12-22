package com.target.ufs.product.dto.response.quota;

import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaAlloc;
import lombok.Data;

import java.util.List;

@Data
public class QuotaVO {

    private AurumProductQuota quota;
    private List<AurumProductQuotaAlloc> allocs;
    private String remainingAmount;
    private String warning;
}