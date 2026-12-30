package com.target.ydbank.iam.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 认证审计日志，对应 iam_audit_log，只增不改不删。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("iam_audit_log")
public class IamAuditLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，固定 IAM */
    private String moduleCode;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作人姓名快照 */
    private String operatorName;

    /** 操作时间 */
    private LocalDateTime operateTime;

    /** 操作类型：LOGIN / LOGOUT / CHANGE_PASSWORD / RESET_PASSWORD / EMERGENCY_RESET */
    private String operateType;

    /** 目标对象类型 */
    private String targetType;

    /** 目标对象 ID */
    private String targetId;

    /** 目标对象名称快照 */
    private String targetName;

    /** 变更前值，JSON 格式 */
    private String beforeValue;

    /** 变更后值，JSON 格式 */
    private String afterValue;

    /** 全链路 traceId */
    private String traceId;

    /** 操作来源 IP */
    private String ip;

    /** 备注 */
    private String remark;
}
