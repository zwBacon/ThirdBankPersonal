package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 产品详情：台账基本信息 + 申报表单分组字段 + 可售渠道。
 */
@Data
public class ProductDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品基本信息与可执行动作 */
    private ProductVO product;

    /** 申报表单分组字段（字段定义驱动，含已保存取值） */
    private List<ProductFieldGroupVO> groups;

    /** 可售渠道与发布状态 */
    private List<ProductChannelVO> channels;
}
