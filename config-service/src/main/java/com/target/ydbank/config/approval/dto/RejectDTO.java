package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审批拒绝请求：拒绝必须填写意见。
 */
@Data
public class RejectDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 拒绝意见 */
    @NotBlank(message = "拒绝意见不能为空")
    @Size(max = 1000, message = "审批意见长度不能超过 1000")
    private String opinion;
}
