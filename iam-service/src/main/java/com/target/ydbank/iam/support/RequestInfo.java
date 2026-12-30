package com.target.ydbank.iam.support;

/**
 * 请求来源信息，用于登录日志与审计留痕。
 *
 * @param ip        来源 IP
 * @param userAgent 客户端 User-Agent
 * @param deviceType 设备类型：WEB / APP / OTHER
 */
public record RequestInfo(String ip, String userAgent, String deviceType) {
}
