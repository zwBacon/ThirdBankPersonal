package com.target.ufs.deposit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.deposit.entity.DepAcctInfoEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DepAcctInfoMapper extends BaseMapper<DepAcctInfoEntity> {
    // 继承 BaseMapper，基础 CRUD 全部可用
    // 复杂统计（如按产品汇总余额）可在此定义
}