package com.target.ufs.common.infra.mybatis;

import com.target.ufs.common.core.constant.DateTimeConstants;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * MyBatis-Plus 通用配置（S4 从产品中心 {@code ProductBizProperties} 部分上提）。
 *
 * <p>前缀：{@code common.mybatis-plus.*}。</p>
 *
 * <p><b>auditTimeFormat 迁移说明</b>：默认 {@link DateTimeConstants#DATETIME}（19 位）；
 * 产品中心当前 DB 存 23 位（D3），S5 时通过
 * {@code common.mybatis-plus.audit-time-format: yyyy-MM-dd HH:mm:ss:SSS} 保持 23 位行为；
 * P2 统一 19 位后删除此项。</p>
 *
 * @author ufs-core
 */
@Data
@ConfigurationProperties(prefix = "common.mybatis-plus")
public class MybatisPlusProperties {

    /** 分页每页上限（MP {@code PaginationInnerInterceptor#setMaxLimit}）。 */
    private int maxPageSize = 200;

    /** 分页默认大小（业务侧兜底用）。 */
    private int defaultPageSize = 10;

    /** 审计时间格式（{@code createdAt / updatedAt} 填充用）；默认 19 位，产品中心过渡期配 23 位。 */
    private String auditTimeFormat = DateTimeConstants.DATETIME;
}
