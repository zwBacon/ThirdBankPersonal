package com.target.ydbank.gateway.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.gateway.entity.GwAccessLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 访问日志数据访问，仅写本服务数据库 ydbank_gateway。
 */
@Mapper
public interface GwAccessLogMapper extends BaseMapper<GwAccessLog> {
}
