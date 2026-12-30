package com.target.ydbank.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.iam.entity.IamSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会话记录数据访问。
 */
@Mapper
public interface IamSessionMapper extends BaseMapper<IamSession> {
}
