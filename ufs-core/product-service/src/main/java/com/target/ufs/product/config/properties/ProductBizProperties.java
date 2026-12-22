package com.target.ufs.product.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 产品业务可调参数（B6 新增）。
 * <p>默认值与改造前硬编码一致，前端零变化；yml 可覆盖。</p>
 * <p>扁平结构 {@code product.biz.xxx}，无需 @NestedConfigurationProperty。</p>
 *
 * <p><b>v2.0.0 新增</b>（PRODUCT_BACKEND v2.0.1 §14.5 / §14.7）：</p>
 * <ul>
 *   <li>{@link #nextCodeSeqPrefix} —— next-code 编码前缀（默认 "PRD"）</li>
 *   <li>{@link #nextCodeReserveTtl} —— next-code 预占 TTL（默认 300s）</li>
 *   <li>{@link #idempotencyTtl} —— 幂等键 TTL（默认 300s）</li>
 * </ul>
 */
@Data
@ConfigurationProperties(prefix = "product.biz")
public class ProductBizProperties {

    // ========== 操作人 ==========
    /** 未接入认证前的默认操作人ID */
    private String defaultOperatorId = "1001";
    /** 默认操作人姓名（审计日志、审批实例填充） */
    private String defaultOperatorName = "系统用户";
    /** 默认操作人角色（审计日志填充） */
    private String defaultOperatorRole = "ADMIN";

    // ========== 分页 ==========
    private int defaultPageSize = 10;
    private int maxPageSize = 200;
    private int auditPageSize = 20;

    // ========== 导出 ==========
    private int exportMaxRows = 50000;

    // ========== 产品看板 ==========
    private int dashboardTrendMonths = 8;
    private int dashboardExpireTopN = 4;
    private int dashboardActivityTopN = 5;
    private int dashboardSalesTopN = 5;

    // ========== 销售/收益统计 ==========
    private int salesDashboardRankLimit = 10;
    private String salesDefaultTimerange = "month";
    private String profitDefaultTimerange = "year";

    // ========== 到期 ==========
    /** 剩余天数 <= 该值判定为紧急 */
    private int expireUrgentDays = 7;
    /** 剩余天数 <= 该值判定为重要（当前代码为 30） */
    private int expireImportantDays = 30;
    /** 剩余天数 <= 该值判定为普通（保留位，暂无消费方） */
    private int expireNormalDays = 30;

    // ========== 额度 ==========
    private int quotaWarnThresholdDefault = 15;

    // ========== 提醒 ==========
    private String reminderDefaultChannel = "SMS";

    // ========== 通用 ==========
    private String defaultIpAddress = "127.0.0.1";

    // ========== v2.0.0 新增：next-code ==========
    /** next-code 编码前缀（默认 "PRD"） */
    private String nextCodeSeqPrefix = "PRD";

    /** next-code 预占 TTL（秒，默认 300） */
    private int nextCodeReserveTtl = 30000;

    // ========== v2.0.0 新增：幂等键 ==========
    /** 幂等键 TTL（秒，默认 300） */
    private int idempotencyTtl = 300;


    // ========== v2.1.0 新增：额度调整幂等 ==========
    /** 额度 adjust / release / confirm 幂等 TTL（秒，默认 300） */
    private int quotaAdjustIdempotentTtl = 300;

    // ========== v2.1.0 新增：销售文件上传 ==========
    /** 上传文件落盘根目录 */
    private String uploadDir = "./uploads";
    /** 单文件大小上限（MB） */
    private int uploadMaxSizeMb = 20;

        // ========== v2.0.0+ 新增：next-code 加固 ==========
    /** 每日编码序列预警阈值（默认 900）；超过打 WARN 日志 */
    private int nextCodeWarnThreshold = 900;

    /** 每日编码序列硬上限（默认 999）；超过抛 P24001 */
    private int nextCodeMaxSeqPerDay = 999;

    /** Redis 不可用时是否降级到 DB sequence（默认 true；生产强烈建议 true） */
    private boolean nextCodeFallbackEnabled = true;

    /** 单次编码生成的最大重试次数（SETNX 冲突重试，默认 3） */
    private int nextCodeMaxRetries = 3;
}
