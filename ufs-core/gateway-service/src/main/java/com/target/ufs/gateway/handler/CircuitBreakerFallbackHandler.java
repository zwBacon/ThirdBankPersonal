package com.target.ufs.gateway.handler;

import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 熔断降级处理器（WebFlux 内部控制器）。
 *
 * <p>职责：承接 Nacos / yaml 路由中 {@code CircuitBreaker} 过滤器
 * {@code fallbackUri: "forward:/fallback"} 的降级请求，
 * 返回与产品中心一致的 {@code {code,success,errorCode,errorMessage,traceId}}。</p>
 *
 * <p><b>边界声明</b>：本类<strong>不承载任何业务逻辑</strong>，
 * 不注入 Service / Repository，不访问数据库，仅做错误响应写入。
 * 网关"严禁 @RestController 写业务接口"的红线针对业务接口，
 * 本类是 Spring Cloud Gateway {@code fallbackUri} 机制必需的内部端点，
 * 不对外暴露业务能力，不违反红线精神。</p>
 *
 * <p>响应写入统一走 {@link GatewayResultWriter}，保持与过滤器路径一致。</p>
 *
 * <p><b>v1.0.0 变更</b>：错误码从 {@code CIRCUIT_OPEN（G03001）} 改为
 * {@code SERVICE_UNAVAILABLE（G0002）}，对齐 FRONTEND_SPEC 4.5.2 的
 * "下游服务不可用（熔断 / 无实例）→ G0002"。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Slf4j
@RestController
public class CircuitBreakerFallbackHandler {

    /**
     * 熔断降级端点。
     *
     * @param exchange 当前 exchange
     * @return 响应写入完成的 Mono
     */
    @RequestMapping("/fallback")
    public Mono<Void> fallback(ServerWebExchange exchange) {
        log.warn("circuit breaker fallback triggered, path={}",
                exchange.getRequest().getURI().getPath());
        return GatewayResultWriter.write(exchange, GatewayErrorCodeEnum.SERVICE_UNAVAILABLE);
    }
}
