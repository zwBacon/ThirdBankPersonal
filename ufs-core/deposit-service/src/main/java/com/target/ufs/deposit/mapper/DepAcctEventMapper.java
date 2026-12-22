package com.target.ufs.deposit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.deposit.entity.DepAcctEventEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DepAcctEventMapper extends BaseMapper<DepAcctEventEntity> {
    // 基础CRUD继承自BaseMapper
    // 如有复杂报表统计（按日汇总、按账户汇总），可在此定义，并在XML中实现
}