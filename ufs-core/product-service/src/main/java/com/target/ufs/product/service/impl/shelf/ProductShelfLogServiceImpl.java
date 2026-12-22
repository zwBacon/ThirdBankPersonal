package com.target.ufs.product.service.impl.shelf;

import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.ShelfActionEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.entity.shelf.AurumProductShelfLog;
import com.target.ufs.product.mapper.shelf.AurumProductShelfLogMapper;
import com.target.ufs.product.service.shelf.ProductShelfLogService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductShelfLogServiceImpl implements ProductShelfLogService {

    private final AurumProductShelfLogMapper shelfLogMapper;
    private final UserContext userContext;

    @Override
    public void log(AurumProductShelf shelf, String status, String ipAddress, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        // P4：使用入参 operatorId 而非重复读取 userContext.getOperatorIdStr（口径统一）
        String opId = operatorId == null ? userContext.getOperatorIdStr() : String.valueOf(operatorId);

        AurumProductShelfLog logEntity = new AurumProductShelfLog();
        logEntity.setProductId(shelf.getProductId());
        logEntity.setShelfId(String.valueOf(shelf.getId()));
        logEntity.setProductName(shelf.getProductName());
        logEntity.setProductCode(shelf.getProductCode());
        logEntity.setActionType(shelf.getActionType());
        logEntity.setReason(shelf.getUnshelfReason());
        logEntity.setChannels(shelf.getChannels());
        logEntity.setOperatorId(opId);
        logEntity.setOperatorName(userContext.getOperatorName());
        // C 档：原硬编码 "PRODUCT_MANAGER" → 从 UserContext 读取角色
        logEntity.setOperatorRole(userContext.getOperatorRole());
        logEntity.setStatus(status);
        logEntity.setIpAddress(ipAddress);
        logEntity.setExecutedAt(now);
        logEntity.setCreatedBy(opId);
        logEntity.setCreatedAt(now);
        logEntity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);
        shelfLogMapper.insert(logEntity);
    }

    @Override
    public Page<AurumProductShelfLog> page(Integer pageNum, Integer pageSize,
                                           Long productId, String actionType, String operatorId,
                                           String executedAtStart, String executedAtEnd) {
        Page<AurumProductShelfLog> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductShelfLog> w = new LambdaQueryWrapper<>();
        w.eq(productId != null, AurumProductShelfLog::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(actionType), AurumProductShelfLog::getActionType, actionType)
                .eq(StringUtils.hasText(operatorId), AurumProductShelfLog::getOperatorId, operatorId)
                .ge(StringUtils.hasText(executedAtStart), AurumProductShelfLog::getExecutedAt,
                        ProductDateRangeUtils.toDayStart(executedAtStart))
                .le(StringUtils.hasText(executedAtEnd), AurumProductShelfLog::getExecutedAt,
                        ProductDateRangeUtils.toDayEnd(executedAtEnd))
                .orderByDesc(AurumProductShelfLog::getExecutedAt);
        return shelfLogMapper.selectPage(page, w);
    }

    /**
     * C 档：动作类型由手写 List.of("ON_SHELF","OFF_SHELF","ROLLBACK") 改为遍历 {@link ShelfActionEnum#values()}。
     */
    @Override
    public Map<String, Long> actionCount(Long productId) {
        LambdaQueryWrapper<AurumProductShelfLog> base = new LambdaQueryWrapper<>();
        base.eq(productId != null, AurumProductShelfLog::getProductId,
                productId == null ? null : String.valueOf(productId));

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", shelfLogMapper.selectCount(base));
        for (ShelfActionEnum e : ShelfActionEnum.values()) {
            LambdaQueryWrapper<AurumProductShelfLog> w = new LambdaQueryWrapper<>();
            w.eq(productId != null, AurumProductShelfLog::getProductId,
                            productId == null ? null : String.valueOf(productId))
                    .eq(AurumProductShelfLog::getActionType, e.getCode());
            counts.put(e.getCode(), shelfLogMapper.selectCount(w));
        }
        return counts;
    }
}
