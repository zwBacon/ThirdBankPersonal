package com.target.ydbank.iam.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 登录日志，对应 iam_login_log。
 * <p>
 * 每次登录（成功/失败）都完整记录，超级管理员登录同样记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("iam_login_log")
public class IamLoginLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户 ID，用户名不存在时为空 */
    private Long userId;

    /** 登录用户名快照 */
    private String username;

    /** 登录来源 IP */
    private String loginIp;

    /** 登录时间 */
    private LocalDateTime loginTime;

    /** 登录结果：SUCCESS / FAIL */
    private String loginResult;

    /** 失败原因 */
    private String failReason;

    /** 设备类型：WEB / APP / OTHER */
    private String deviceType;

    /** 客户端 User-Agent */
    private String userAgent;

    /** 全链路 traceId */
    private String traceId;
}
