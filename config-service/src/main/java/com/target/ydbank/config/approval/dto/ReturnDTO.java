package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审批退回请求：按节点退回策略执行，意见非必填。
 */
@Data
public class ReturnDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 退回意见 */
    @Size(max = 1000, message = "审批意见长度不能超过 1000")
    private String opinion;
}
