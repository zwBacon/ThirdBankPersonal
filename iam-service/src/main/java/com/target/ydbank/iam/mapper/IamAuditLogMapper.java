package com.target.ydbank.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.iam.entity.IamAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 认证审计日志数据访问，只增不改不删。
 */
@Mapper
public interface IamAuditLogMapper extends BaseMapper<IamAuditLog> {
}
