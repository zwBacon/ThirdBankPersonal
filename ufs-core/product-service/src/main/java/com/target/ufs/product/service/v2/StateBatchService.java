package com.target.ufs.product.service.v2;

import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.StateBatchRequest;
import com.target.ufs.product.dto.v2.response.ProductStateLite;
import com.target.ufs.product.entity.product.AurumProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T11：台账批量状态（契约 §2.12）。
 *
 * <p>返回 {@code {productId: ProductStateLite}}，复用单条状态的同一实现；上限 200，超出返回 4013。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StateBatchService {

    public static final int MAX_BATCH = 200;

    private final ProductStateQueryService stateQueryService;

    @Transactional(readOnly = true)
    public Map<String, ProductStateLite> batch(StateBatchRequest req) {
        if (req == null || req.getIds() == null || req.getIds().isEmpty()) {
            throw new V2BizException(ErrorCodeEnum.PRODUCT_ID_LIST_EMPTY);
        }
        Set<String> ids = new LinkedHashSet<>(req.getIds());
        if (ids.size() > MAX_BATCH) {
            throw new V2BizException(ErrorCodeEnum.BATCH_SIZE_EXCEED);
        }

        boolean withIssue = req.getWithIssue() != null && req.getWithIssue() == 1;
        boolean withChannel = req.getWithChannel() != null && req.getWithChannel() == 1;

        Map<String, ProductStateLite> result = new LinkedHashMap<>();
        for (String id : ids) {
            if (id == null || id.isBlank()) {
                continue;
            }
            try {
                AurumProduct p = stateQueryService.load(id);
                result.put(p.getProductCode(), stateQueryService.toLite(p, withIssue, withChannel));
            } catch (V2BizException e) {
                if (e.getErrorCode() != ErrorCodeEnum.PRODUCT_NOT_EXIST) {
                    throw e;
                }
                log.warn("state-batch 跳过不存在的产品: {}", id);
            }
        }
        return result;
    }

    /** 供单测：ids 去重后是否超限。 */
    public static boolean exceedsLimit(List<String> ids) {
        return ids != null && new LinkedHashSet<>(ids).size() > MAX_BATCH;
    }
}
