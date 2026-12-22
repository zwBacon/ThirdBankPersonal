package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.util.DictCompatMapper;
import com.target.ufs.product.dto.v2.response.DictBatchResp;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.dict.AurumDictType;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.mapper.dict.AurumDictTypeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * T05：字典批量查询（契约 §2.7）。
 *
 * <ul>
 *   <li>默认返回 SALE_MODE / DEFAULT_VALUE_SOURCE / ATTACHMENT_GEN_STATUS</li>
 *   <li>URGENCY 复用 CHANGE_LEVEL（对外仍按 URGENCY 回包）</li>
 *   <li>theme 出口兜底：{@code item_extra.theme} → color 映射 → default</li>
 *   <li>v2.0.0：同时下发 {@code types} Map（新契约）与 {@code dicts} 数组（旧契约）；
 *       {@code extra} 输出解析后的对象；补齐 {@code parentCode/groupCode/groupLabel}</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictBatchService {

    private static final List<String> DEFAULT_TYPES =
        new ArrayList<>();

    /**
     * 复用字典：请求码 → 实际字典类型码
     */
    private static final Map<String, String> ALIASES = Map.of("URGENCY", "CHANGE_LEVEL");

    private final AurumDictTypeMapper dictTypeMapper;
    private final AurumDictItemMapper dictItemMapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public DictBatchResp batch(List<String> requestedTypes) {

        List<AurumDictType> aurumDictTypes = dictTypeMapper.selectAllEffectiveDictType();
        List<String> dbTypeCodes = aurumDictTypes.stream()
            .map(AurumDictType::getTypeCode)
            .filter(Objects::nonNull)
            .distinct()
            .toList();

        List<String> merged = new ArrayList<>(requestedTypes == null ? List.of() : requestedTypes);
        Set<String> existed = new HashSet<>(merged);
        for (String code : dbTypeCodes) {
            if (existed.add(code)) {   // 不存在才加，add 返回 true 表示原本没有
                merged.add(code);
            }
        }

        List<String> types = normalize(merged);
        Set<String> sourceTypes = new LinkedHashSet<>();
        for (String t : types) {
            sourceTypes.add(ALIASES.getOrDefault(t, t));
        }

        Map<String, String> typeNames = new LinkedHashMap<>();
        for (AurumDictType type : dictTypeMapper.selectList(Wrappers.<AurumDictType>lambdaQuery()
            .in(AurumDictType::getTypeCode, sourceTypes))) {
            typeNames.put(type.getTypeCode(), type.getTypeName());
        }

        List<AurumDictItem> items = dictItemMapper.selectList(Wrappers.<AurumDictItem>lambdaQuery()
            .in(AurumDictItem::getTypeCode, sourceTypes)
            .orderByAsc(AurumDictItem::getSortOrder));

        Map<String, List<DictBatchResp.Item>> grouped = new LinkedHashMap<>();
        String dictVersion = null;
        for (AurumDictItem item : items) {
            if (!isEnabled(item)) {
                continue;
            }
            grouped.computeIfAbsent(item.getTypeCode(), k -> new ArrayList<>()).add(toItem(item));
            if (item.getUpdatedAt() != null && (dictVersion == null || item.getUpdatedAt().compareTo(dictVersion) > 0)) {
                dictVersion = item.getUpdatedAt();
            }
        }

        // 同时组装 dicts（旧契约）与 types（新契约），两处共享同一个 Dict 实例
        List<DictBatchResp.Dict> dicts = new ArrayList<>(types.size());
        Map<String, DictBatchResp.Dict> typesMap = new LinkedHashMap<>();
        for (String t : types) {
            String sourceType = ALIASES.getOrDefault(t, t);
            DictBatchResp.Dict d = new DictBatchResp.Dict();
            d.setTypeCode(t);                                     // 对外仍按请求码回包
            d.setTypeName(typeNames.get(sourceType));
            d.setItems(grouped.getOrDefault(sourceType, List.of()));
            dicts.add(d);
            typesMap.put(t, d);
        }

        DictBatchResp resp = new DictBatchResp();
        resp.setDictVersion(dictVersion == null ? "v1" : dictVersion);
        resp.setDicts(dicts);
        resp.setTypes(typesMap);
        return resp;
    }

    // ==================== 内部 ====================

    private List<String> normalize(List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            return DEFAULT_TYPES;
        }
        Set<String> dedup = new LinkedHashSet<>();
        for (String t : requested) {
            if (t != null && !t.isBlank()) {
                dedup.add(t.trim());
            }
        }
        return dedup.isEmpty() ? DEFAULT_TYPES : new ArrayList<>(dedup);
    }

    private DictBatchResp.Item toItem(AurumDictItem item) {
        DictBatchResp.Item out = new DictBatchResp.Item();
        out.setCode(item.getItemCode());
        out.setLabel(item.getItemLabel());
        out.setValue(item.getItemValue());
        out.setSortOrder(parseInt(item.getSortOrder()));

        // extra：解析为对象下发（前端 extraOf() 依赖对象形态）
        JsonNode extra = readJson(item.getItemExtra());
        out.setExtra(extra);

        // theme：item_extra.theme → color 映射 → default
        out.setTheme(DictCompatMapper.themeOf(textOf(extra, "theme"), textOf(extra, "color")));

        // 级联 / 分组：从 item_extra 读取（若实体新增了对应列，改用 firstText 优先取实体列即可）
        out.setParentCode(textOf(extra, "parentCode"));
        out.setGroupCode(textOf(extra, "groupCode"));
        out.setGroupLabel(textOf(extra, "groupLabel"));
        return out;
    }

    private boolean isEnabled(AurumDictItem item) {
        String flag = item.getEnabledFlag();
        return BoolStrEnum.TRUE.getCode().equalsIgnoreCase(flag) || "1".equals(flag);
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("字典 item_extra 解析失败，theme 走默认: {}", json);
            return null;
        }
    }

    private String textOf(JsonNode node, String field) {
        return node == null || !node.hasNonNull(field) ? null : node.get(field).asText();
    }

    private Integer parseInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
