package com.target.ufs.product.service.v2.support;

import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.product.AurumProduct;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 乐观锁断言：CAS 失败返回 P01004，并把最新状态带回前端。
 */
@Component
public class OptimisticLockSupport {

    public void assertVersion(Integer expected, AurumProduct product) {
        if (expected == null) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", java.util.List.of(
                            Map.of("fieldCode", "expectedVersion", "code", "REQUIRED"))));
        }
        int actual = product.getVersion() == null ? 0 : product.getVersion();
        if (!expected.equals(actual)) {
            throw new V2BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED, conflictData(product, actual));
        }
    }

    /** P01004 的 data：只带六组状态与 version，避免前端二次拉取。 */
    public Map<String, Object> conflictData(AurumProduct product, int actualVersion) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("version", actualVersion);
        if (product != null) {
            m.put("productId", product.getId() == null ? null : String.valueOf(product.getId()));
            m.put("productCode", product.getProductCode());
            m.put("lifecycleStage", product.getLifecycleStage());
            m.put("salesStatus", product.getSalesStatus());
            m.put("globalListingStatus", product.getGlobalListingStatus());
        }
        return m;
    }
}
