package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.entity.PltApprovalHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批历史数据访问：只读留痕，仅新增与按实例查询。
 */
@Mapper
public interface PltApprovalHistoryMapper extends BaseMapper<PltApprovalHistory> {
}
