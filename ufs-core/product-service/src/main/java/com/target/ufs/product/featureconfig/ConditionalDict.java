package com.target.ufs.product.featureconfig;

import lombok.Data;

/**
 * 条件字典（FEATURE_CONFIG_CONTRACT v1.0.2 §6 ConditionalDict）。
 *
 * <p>当 {@code when} 满足时，下拉的 dictCode 切换为 {@code dictCode}。</p>
 */
@Data
public class ConditionalDict {

    private ConditionGroup when;

    private String dictCode;
}
