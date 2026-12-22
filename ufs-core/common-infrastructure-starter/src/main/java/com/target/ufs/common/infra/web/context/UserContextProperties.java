package com.target.ufs.common.infra.web.context;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 操作人上下文默认值配置（S4 从产品中心 {@code ProductBizProperties} 的 default-operator-* 上提）。
 *
 * <p>前缀：{@code common.user-context.*}。</p>
 *
 * @author ufs-core
 */
@Data
@ConfigurationProperties(prefix = "common.user-context")
public class UserContextProperties {

    /** 无请求上下文时的默认操作人 ID。 */
    private String defaultOperatorId = "1001";

    /** 无请求上下文时的默认操作人姓名。 */
    private String defaultOperatorName = "系统用户";

    /** 无请求上下文时的默认操作人角色（逗号分隔）。 */
    private String defaultOperatorRole = "ADMIN";
}
