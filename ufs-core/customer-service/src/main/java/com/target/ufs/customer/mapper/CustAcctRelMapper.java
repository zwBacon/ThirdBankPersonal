package com.target.ufs.customer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.customer.entity.CustAcctRelEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustAcctRelMapper extends BaseMapper<CustAcctRelEntity> {
    // 继承 BaseMapper，基础 CRUD 全都有
    // 如果有复杂联表查询（如关联账户表、客户表），在此添加自定义方法
}