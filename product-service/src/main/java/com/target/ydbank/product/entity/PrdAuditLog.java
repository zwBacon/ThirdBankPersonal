package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 产品审计日志，对应 prd_audit_log：只增不改不删。
 * <p>
 * 依据《全局规约》6.6、《产品中心》11.10：产品要素与利率变更、上下架、文件生成与删除均需留痕。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_audit_log")
public class PrdAuditLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，固定 PRODUCT */
    private String moduleCode;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作人姓名快照 */
    private String operatorName;

    /** 操作时间 */
    private LocalDateTime operateTime;

    /** 操作类型 */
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
