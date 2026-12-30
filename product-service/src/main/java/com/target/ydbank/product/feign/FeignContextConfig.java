package com.target.ydbank.product.feign;

import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.UserContextHolder;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Feign 上下文透传：把网关签发的用户与模块上下文带给配置中心内部契约。
 * <p>
 * 依据 R-037：服务间调用不信任前端传入的上下文，只透传下游已校验的身份；
 * 配置中心平台能力表要求 {@code X-Module-Code}，文件与审批数据按 PRODUCT 模块归属（R-021）。
 */
@Configuration
public class FeignContextConfig {

    private static final String USER_ID_HEADER = "X-User-Id";

    private static final String SUPER_ADMIN_HEADER = "X-Super-Admin";

    private static final String MODULE_CODE_HEADER = "X-Module-Code";

    @Bean
    public RequestInterceptor userContextRequestInterceptor() {
        return template -> {
            Long userId = UserContextHolder.get();
            if (userId != null) {
                template.header(USER_ID_HEADER, String.valueOf(userId));
            }
            template.header(SUPER_ADMIN_HEADER, String.valueOf(UserContextHolder.isSuperAdmin()));
            template.header(MODULE_CODE_HEADER, ProductConstants.MODULE_CODE);
        };
    }
}
