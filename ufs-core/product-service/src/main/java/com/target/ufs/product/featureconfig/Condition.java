package com.target.ufs.product.featureconfig;

import lombok.Data;

/**
 * 单条件（FEATURE_CONFIG_CONTRACT v1.0.2 §6 Condition）。
 *
 * <p>{@code op} 值域：'eq'|'ne'|'in'|'notIn'|'truthy'|'falsy'|'gt'|'lt'|'contains'。</p>
 */
@Data
public class Condition {

    /** 字段 key */
    private String field;

    /** 操作符 */
    private String op;

    /** 比较值（op=truthy/falsy 可省略） */
    private Object value;
}
