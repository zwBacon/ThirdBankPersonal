package com.target.ufs.customer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.customer.entity.CustBaseInfoEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustBaseInfoMapper extends BaseMapper<CustBaseInfoEntity> {
    // 基础 CRUD 全部继承，若有复杂联表查询可在此定义
}