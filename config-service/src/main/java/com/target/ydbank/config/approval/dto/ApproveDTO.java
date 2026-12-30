package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审批通过请求：意见是否必填由节点属性决定。
 */
@Data
public class ApproveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审批意见 */
    @Size(max = 1000, message = "审批意见长度不能超过 1000")
    private String opinion;
}
