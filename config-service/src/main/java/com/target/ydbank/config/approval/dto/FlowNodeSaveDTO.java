package com.target.ydbank.config.approval.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 节点编排请求：模板节点一次性提交，至少保留一个节点（R-014）。
 */
@Data
public class FlowNodeSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标模块编码：产品中心显式传 PRODUCT，仅当当前用户模块范围覆盖时采纳 */
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 节点列表，顺序即节点顺序 */
    @Valid
    @NotEmpty(message = "审批流至少保留一个节点")
    private List<NodeDTO> nodes;
}
