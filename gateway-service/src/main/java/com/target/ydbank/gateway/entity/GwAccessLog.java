package com.target.ydbank.gateway.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 访问日志，对应 gw_access_log（数据库：ydbank_gateway）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gw_access_log")
public class GwAccessLog extends BaseEntity {

    /** 全链路 traceId */
    private String traceId;

    /** 请求归属模块编码 */
    private String moduleCode;

    /** 请求路径 */
    private String requestPath;

    /** HTTP 方法 */
    private String requestMethod;

    /** URL 查询参数，敏感字段已脱敏 */
    private String queryParams;

    /** 请求体参数，敏感字段已脱敏 */
    private String requestParams;

    /** 客户端 IP */
    private String clientIp;

    /** 用户 ID，白名单接口为空 */
    private Long userId;

    /** 用户名快照 */
    private String username;

    /** 请求耗时（毫秒） */
    private Long costMs;

    /** HTTP 响应码 */
    private Integer responseCode;

    /** 访问时间 */
    private LocalDateTime accessTime;

    /** 客户端 User-Agent */
    private String userAgent;
}
