package com.target.ufs.product.service.impl.lifecycle;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.lifecycle.LifecycleCreateRequest;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.lifecycle.AurumProductLifecycleMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.lifecycle.ProductLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductLifecycleServiceImpl implements ProductLifecycleService {

    private final AurumProductLifecycleMapper lifecycleMapper;
    private final AurumProductMapper productMapper;
    private final UserContext userContext;

    @Override
    public List<AurumProductLifecycle> listByProduct(Long productId) {
        return lifecycleMapper.selectList(
                new LambdaQueryWrapper<AurumProductLifecycle>()
                        .eq(AurumProductLifecycle::getProductId, String.valueOf(productId))
                        .orderByAsc(AurumProductLifecycle::getSortOrder)
                        .orderByDesc(AurumProductLifecycle::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(LifecycleCreateRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }
        addNode(request.getProductId(), request.getNodeStatus(), request.getActionName(), request.getRemark(), operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addNode(Long productId, String nodeStatus, String actionName, String remark, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        Long count = lifecycleMapper.selectCount(
                new LambdaQueryWrapper<AurumProductLifecycle>()
                        .eq(AurumProductLifecycle::getProductId, String.valueOf(productId)));
        int sortOrder = count == null ? 1 : count.intValue() + 1;

        AurumProductLifecycle lifecycle = new AurumProductLifecycle();
        lifecycle.setProductId(String.valueOf(productId));
        lifecycle.setNodeStatus(nodeStatus);
        lifecycle.setNodeLabel(resolveNodeLabel(nodeStatus));
        lifecycle.setActionName(StringUtils.hasText(actionName) ? actionName : resolveNodeLabel(nodeStatus));
        lifecycle.setOperatorId(opId);
        lifecycle.setOperatorName(userContext.getOperatorName());
        lifecycle.setReachedAt(now);
        lifecycle.setRemark(remark);
        lifecycle.setReachedFlag(BoolStrEnum.TRUE.getCode());
        lifecycle.setSortOrder(String.valueOf(sortOrder));
        lifecycle.setCreatedBy(opId);
        lifecycle.setCreatedAt(now);
        lifecycle.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        lifecycle.setVersion(ProductConstants.INITIAL_VERSION);

        lifecycleMapper.insert(lifecycle);
    }

    /**
     * B8：从 ProductStatusEnum.of(status).getDesc() 取；未知状态回退原值。
     */
    private String resolveNodeLabel(String nodeStatus) {
        ProductStatusEnum e = ProductStatusEnum.of(nodeStatus);
        return e != null ? e.getDesc() : nodeStatus;
    }
}
