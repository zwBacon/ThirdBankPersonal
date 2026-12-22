package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.dto.v2.response.LifecycleEventsResp;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.lifecycle.AurumProductLifecycleMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.v2.support.DictLabelResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * T12：生命周期事件（契约 §2.13）。
 *
 * <p>事件写入见 T01 {@code LifecycleEventWriter}；本接口只读，eventLabel 取字典 LIFECYCLE_EVENT。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LifecycleEventQueryService {

    private static final int PAGE_SIZE = 200;

    private final AurumProductLifecycleMapper lifecycleMapper;
    private final AurumProductMapper productMapper;
    private final DictLabelResolver dictLabelResolver;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public LifecycleEventsResp get(String productId) {
        List<AurumProductLifecycle> rows = query(productId);
        if (rows.isEmpty() && productId != null && productId.matches("\\d+")) {
            AurumProduct p = productMapper.selectById(Long.valueOf(productId));
            if (p != null) {
                rows = query(p.getProductCode());
            }
        }

        boolean hasMore = rows.size() > PAGE_SIZE;
        List<AurumProductLifecycle> page = hasMore ? rows.subList(0, PAGE_SIZE) : rows;
        Map<String, String> labels = dictLabelResolver.labels("LIFECYCLE_EVENT");

        List<LifecycleEventsResp.Event> events = new ArrayList<>();
        for (AurumProductLifecycle row : page) {
            events.add(toEvent(row, labels));
        }

        LifecycleEventsResp resp = new LifecycleEventsResp();
        resp.setEvents(events);
        resp.setHasMore(hasMore);
        return resp;
    }

    // ==================== 组装 ====================

    private LifecycleEventsResp.Event toEvent(AurumProductLifecycle row, Map<String, String> labels) {
        LifecycleEventsResp.Event out = new LifecycleEventsResp.Event();
        out.setEventId(row.getId() == null ? null : String.valueOf(row.getId()));
        out.setEventType(row.getEventType());
        out.setEventLabel(eventLabel(row.getEventType(), labels));
        out.setOccurredAt(row.getEventTime() != null ? row.getEventTime() : row.getReachedAt());

        LifecycleEventsResp.Operator operator = new LifecycleEventsResp.Operator();
        operator.setId(row.getOperatorId());
        operator.setName(row.getOperatorName());
        out.setOperator(operator);

        out.setSummary(row.getRemark() != null && !row.getRemark().isBlank()
                ? row.getRemark() : row.getNodeLabel());
        out.setDetail(detailOf(row.getRemark()));
        out.setSource("SYSTEM");
        return out;
    }

    /** 字典优先，枚举兜底，最后回落原码。 */
    public static String eventLabel(String eventType, Map<String, String> labels) {
        if (eventType == null) {
            return null;
        }
        String dict = labels.get(eventType);
        if (dict != null) {
            return dict;
        }
        LifecycleEventTypeEnum e = LifecycleEventTypeEnum.of(eventType);
        return e == null ? eventType : e.getLabel();
    }

    private Object detailOf(String remark) {
        if (remark == null || !remark.trim().startsWith("{")) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(remark);
            return objectMapper.convertValue(node, Object.class);
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 数据加载 ====================

    private List<AurumProductLifecycle> query(String productId) {
        if (productId == null || productId.isBlank()) {
            return List.of();
        }
        return lifecycleMapper.selectList(Wrappers.<AurumProductLifecycle>lambdaQuery()
                .eq(AurumProductLifecycle::getProductId, productId)
                .orderByDesc(AurumProductLifecycle::getEventTime)
                .orderByDesc(AurumProductLifecycle::getReachedAt)
                .orderByDesc(AurumProductLifecycle::getId)
                .last("limit " + (PAGE_SIZE + 1)));
    }
}
