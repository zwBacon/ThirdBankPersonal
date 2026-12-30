package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductShelfLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 上下架操作记录数据访问：查询条件由服务层组装，记录只增不改。
 */
@Mapper
public interface PrdProductShelfLogMapper extends BaseMapper<PrdProductShelfLog> {
}
