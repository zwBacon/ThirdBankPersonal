package com.target.ufs.product.mapper.product;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.product.AurumProduct;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AurumProductMapper extends BaseMapper<AurumProduct> {
    // 复杂查询可在此处自定义 SQL
}