package com.target.ufs.product.dto.response.param;

import com.target.ufs.product.entity.param.AurumProductParam;
import lombok.Data;

import java.util.List;

@Data
public class ProductParamVO {
    private Long productId;
    
    // 继承参数（只读，通常来自模板或系统默认）
    private List<AurumProductParam> inherited;
    
    // 自定义参数（可编辑）
    private List<AurumProductParam> custom;
}