package com.target.ufs.product.v2;

import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.service.v2.support.OptimisticLockSupport;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * T01：乐观锁 CAS。
 */
class OptimisticLockSupportTest {

    private final OptimisticLockSupport support = new OptimisticLockSupport();

    @Test
    void matchingVersion_passes() {
        AurumProduct p = new AurumProduct();
        p.setVersion(3);
        assertThatCode(() -> support.assertVersion(3, p)).doesNotThrowAnyException();
    }

    @Test
    void staleVersion_conflictsWithP01004AndLatestState() {
        AurumProduct p = new AurumProduct();
        p.setId(9L);
        p.setProductCode("PRD001");
        p.setVersion(5);
        p.setLifecycleStage("ISSUED");
        p.setSalesStatus("ON_SALE");
        p.setGlobalListingStatus("LISTED");

        assertThatThrownBy(() -> support.assertVersion(4, p))
                .isInstanceOf(V2BizException.class)
                .satisfies(e -> {
                    V2BizException ex = (V2BizException) e;
                    assertThat(ex.getErrorCode().getCode()).isEqualTo("P01004");
                    assertThat(ex.getData()).isInstanceOf(java.util.Map.class);
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> data = (java.util.Map<String, Object>) ex.getData();
                    assertThat(data).containsEntry("version", 5).containsEntry("productCode", "PRD001");
                });
    }

    @Test
    void missingExpectedVersion_rejected() {
        AurumProduct p = new AurumProduct();
        p.setVersion(1);
        assertThatThrownBy(() -> support.assertVersion(null, p))
                .isInstanceOf(V2BizException.class)
                .satisfies(e -> assertThat(((V2BizException) e).getErrorCode().getCode())
                        .isEqualTo("P01109"));
    }
}
