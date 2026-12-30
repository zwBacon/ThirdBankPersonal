package com.target.ydbank.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.iam.entity.IamPasswordResetLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 密码重置记录数据访问。
 */
@Mapper
public interface IamPasswordResetLogMapper extends BaseMapper<IamPasswordResetLog> {
}
