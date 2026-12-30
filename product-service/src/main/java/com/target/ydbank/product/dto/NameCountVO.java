package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 看板分组统计项：维度名称与数量。
 */
@Data
public class NameCountVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 维度名称（状态编码或产品类型编码） */
    private String name;

    /** 数量 */
    private Long total;
}
