package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批节点数据访问：节点编排与快照来源，查询按 flow_id 升序返回。
 */
@Mapper
public interface PltApprovalNodeMapper extends BaseMapper<PltApprovalNode> {
}
