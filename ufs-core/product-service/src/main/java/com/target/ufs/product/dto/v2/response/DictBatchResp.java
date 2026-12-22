package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * T05：字典批量查询响应（契约 §2.7）。
 *
 * <p>{@code items[].theme} 取 {@code item_extra.theme}，缺失时按 color→theme 兜底。</p>
 *
 * <p>v2.0.0：
 * <ul>
 *   <li>新增 {@link #types}（以请求 typeCode 为 key 的 Map），前端 useDict.ts 直接 {@code res.data.types[code]} 索引；</li>
 *   <li>{@link #dicts} 数组保留，兼容旧客户端；</li>
 *   <li>{@link Item#extra} 由 JSON 字符串改为解析后的 {@link JsonNode}，前端 extraOf() 可直接取 {@code .icon}/{@code .color}；</li>
 *   <li>{@link Item} 新增 {@code parentCode/groupCode/groupLabel}，支撑前端级联过滤与分组渲染。</li>
 * </ul>
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DictBatchResp {

    /** 字典版本：取本次涉及字典项的最大 updated_at，无数据时 v1 */
    private String dictVersion;

    /** 旧契约：数组形态，保留兼容 */
    private List<Dict> dicts;

    /** 新契约：以请求 typeCode 为 key（含别名回包），前端 useDict 直接索引 */
    private Map<String, Dict> types;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Dict {
        private String typeCode;
        private String typeName;
        private List<Item> items;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Item {
        private String code;
        private String label;
        private String value;
        private String theme;

        /** v2.0.0：由 JSON 字符串改为解析后的对象；原串解析失败时为 null（前端走 theme 兜底） */
        private JsonNode extra;

        private Integer sortOrder;

        // ==================== v2.0.0 级联 / 分组 ====================
        /** 级联父项 code（FEATURE_CONFIG_CONTRACT §8） */
        private String parentCode;
        /** 分组标识（FEATURE_CONFIG_CONTRACT §9） */
        private String groupCode;
        /** 分组标题，前端直接展示，不写映射 */
        private String groupLabel;
    }
}
