package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 产品变更发起请求：存续期要素更正与调整。
 */
@Data
public class ChangeInitiateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 变更原因 */
    @Size(max = 500, message = "变更原因最多 500 字")
    private String changeReason;

    /** 变更生效日期，不填即审批通过之日 */
    private LocalDate effectiveDate;

    /** 是否走强制变更通道（仅超级管理员可用） */
    private Boolean force;

    /** 备注 */
    @Size(max = 500, message = "备注最多 500 字")
    private String remark;
}
