package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.enums.ProductStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 产品状态机单元测试：验证《附录 B.1》发行、上架、下架与变更流转口径。
 */
class ProductStateMachineTest {

    @Test
    @DisplayName("发行审批通过可上架，上架后可下架或发起变更")
    void issueApprovedToShelfAndChange() {
        assertTrue(ProductStateMachine.canTransition(ProductStatus.ISSUE_APPROVED, ProductStatus.ON_SHELF));
        assertTrue(ProductStateMachine.canTransition(ProductStatus.OFF_SHELF, ProductStatus.ON_SHELF));
        assertTrue(ProductStateMachine.canTransition(ProductStatus.ON_SHELF, ProductStatus.OFF_SHELF));
        assertTrue(ProductStateMachine.canTransition(ProductStatus.ON_SHELF, ProductStatus.CHANGING));
        assertTrue(ProductStateMachine.canTransition(ProductStatus.CHANGING, ProductStatus.ON_SHELF));
    }

    @Test
    @DisplayName("未发行审批通过的产品不可直接上架")
    void draftCannotGoOnShelf() {
        assertFalse(ProductStateMachine.canTransition(ProductStatus.DRAFT, ProductStatus.ON_SHELF));
        assertFalse(ProductStateMachine.canTransition(ProductStatus.ISSUE_FILLING, ProductStatus.ON_SHELF));
        assertFalse(ProductStateMachine.canTransition(ProductStatus.DECLARE_APPROVED, ProductStatus.ON_SHELF));
    }

    @Test
    @DisplayName("已到期产品无后续流转")
    void expiredHasNoTransitions() {
        assertFalse(ProductStateMachine.canTransition(ProductStatus.EXPIRED, ProductStatus.ON_SHELF));
        assertFalse(ProductStateMachine.canTransition(ProductStatus.EXPIRED, ProductStatus.CHANGING));
    }

    @Test
    @DisplayName("非法流转抛出状态冲突 40001")
    void illegalTransitionRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> ProductStateMachine.assertTransition(ProductStatus.DRAFT, ProductStatus.ON_SHELF));
        assertEquals(ErrorCode.PRODUCT_STATE_CONFLICT, ex.getErrorCode());
        assertDoesNotThrow(() -> ProductStateMachine.assertTransition(ProductStatus.OFF_SHELF,
                ProductStatus.ON_SHELF));
    }

    @Test
    @DisplayName("相同状态与空状态均视为不可流转")
    void sameOrNullNotAllowed() {
        assertFalse(ProductStateMachine.canTransition(ProductStatus.ON_SHELF, ProductStatus.ON_SHELF));
        assertFalse(ProductStateMachine.canTransition(null, ProductStatus.ON_SHELF));
    }
}
