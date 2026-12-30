package com.target.ydbank.config.approval.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 节点编排请求：模板节点一次性提交，至少保留一个节点（R-014）。
 */
@Data
public class FlowNodeSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 节点列表，顺序即节点顺序 */
    @Valid
    @NotEmpty(message = "审批流至少保留一个节点")
    private List<NodeDTO> nodes;
}
