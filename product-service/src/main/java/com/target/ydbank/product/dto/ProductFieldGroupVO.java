package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 申报表单分组：对应《产品中心》11.4 的七组字段，步骤条按分组跟进填写进度。
 */
@Data
public class ProductFieldGroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分组名称 */
    private String groupName;

    /** 分组内字段，按排序号升序 */
    private List<ProductFieldVO> fields;
}
