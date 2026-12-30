package com.target.ydbank.config.approval.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 审批流模板详情：含节点列表，用于流程预览。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FlowDetailVO extends FlowVO {

    private static final long serialVersionUID = 1L;

    /** 节点列表，按节点顺序升序 */
    private List<NodeVO> nodes;
}
