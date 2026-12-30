package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 加签转办请求：任务转由目标用户处理，转办须留痕。
 */
@Data
public class TransferDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 转办目标用户 userId */
    @NotNull(message = "转办目标用户不能为空")
    private Long targetUserId;

    /** 转办说明 */
    @Size(max = 1000, message = "审批意见长度不能超过 1000")
    private String opinion;
}
