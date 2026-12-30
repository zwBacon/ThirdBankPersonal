package com.target.ydbank.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.iam.entity.IamLoginLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志数据访问。
 */
@Mapper
public interface IamLoginLogMapper extends BaseMapper<IamLoginLog> {
}
