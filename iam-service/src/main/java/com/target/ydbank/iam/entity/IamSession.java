package com.target.ydbank.iam.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 会话记录，对应 iam_session。
 * <p>
 * 登录签发的令牌会话，刷新时顺延过期时间，登出后更新状态。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("iam_session")
public class IamSession extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 会话有效 */
    public static final String STATUS_ACTIVE = "ACTIVE";

    /** 已登出 */
    public static final String STATUS_LOGOUT = "LOGOUT";

    /** 用户 ID */
    private Long userId;

    /** 用户名快照 */
    private String username;

    /** 令牌唯一标识（jti） */
    private String tokenId;

    /** 设备类型：WEB / APP / OTHER */
    private String deviceType;

    /** 设备与客户端信息 */
    private String deviceInfo;

    /** 登录来源 IP */
    private String loginIp;

    /** 登录时间 */
    private LocalDateTime loginTime;

    /** 会话过期时间 */
    private LocalDateTime expireTime;

    /** 登出时间 */
    private LocalDateTime logoutTime;

    /** 会话状态：ACTIVE / LOGOUT / EXPIRED / KICKED */
    private String status;
}
