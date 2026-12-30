package com.target.ydbank.iam.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 密码重置记录，对应 iam_password_reset_log。
 * <p>
 * 管理员重置、应急通道重置、首登改密与自助改密均留痕，不记录密码明文或密文。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("iam_password_reset_log")
public class IamPasswordResetLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 操作人 userId，用户自助改密时为本人 */
    private Long operatorId;

    /** 操作人姓名快照 */
    private String operatorName;

    /** 目标用户 ID */
    private Long targetUserId;

    /** 目标用户名快照 */
    private String targetUsername;

    /** 重置类型：ADMIN_RESET / EMERGENCY / FIRST_LOGIN / SELF_CHANGE */
    private String resetType;

    /** 重置时间 */
    private LocalDateTime resetTime;

    /** 备注，应急通道须记录原因 */
    private String remark;

    /** 全链路 traceId */
    private String traceId;
}
