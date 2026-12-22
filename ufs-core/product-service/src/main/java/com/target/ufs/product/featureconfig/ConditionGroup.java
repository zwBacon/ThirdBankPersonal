package com.target.ufs.product.featureconfig;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件组（FEATURE_CONFIG_CONTRACT v1.0.2 §6 ConditionGroup）。
 *
 * <p>{@code conditions} 元素可为 {@link Condition} 或 {@link ConditionGroup}（联合类型）。</p>
 * <p>{@code logic} 值域：'AND' | 'OR'。</p>
 */
@Data
public class ConditionGroup {

    /** 逻辑：'AND' | 'OR' */
    private String logic;

    /** 条件列表（Condition 或 ConditionGroup） */
    private List<Object> conditions = new ArrayList<>();
}
