package com.target.ufs.gateway.filter.auth;

import com.target.ufs.gateway.constant.FilterOrderConstants;
import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.gateway.constant.GatewayHeaderConstants;
import com.target.ufs.gateway.config.properties.GatewayBizProperties;
import com.target.ufs.gateway.config.properties.JwtProperties;
import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import com.target.ufs.gateway.result.GatewayResult;
import com.target.ufs.gateway.util.JsonUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

/**
 * JWT 鉴权过滤器（含白名单判断）。
 *
 * <p>职责（按执行顺序）：</p>
 * <ol>
 *     <li><b>白名单判断</b>：命中 {@code gateway.biz.whitelist} 的 Ant 风格路径，
 *         剥离客户端伪造的用户 Header 后直接放行，不验签；</li>
 *     <li><b>鉴权开关关闭</b>（{@code gateway.biz.auth.enabled=false}）：
 *         剥离伪造头，注入 {@code mock-*} 后放行；</li>
 *     <li><b>鉴权开关开启</b>：
 *         <ul>
 *             <li>从 {@code Authorization: Bearer <token>} 提取 Token；</li>
 *             <li>使用 HS256 验签，校验 issuer 与 exp；</li>
 *             <li>解析 userId / userName / roles / orgCode / permissions，
 *                 剥离同名 Header 后写为标准透传头；</li>
 *             <li>将 userId 写入 {@link GatewayConstants#ATTR_USER_ID}，供 AccessLogFilter 使用。</li>
 *         </ul>
 *     </li>
 * </ol>
 *
 * <p>执行顺序：{@link FilterOrderConstants#AUTH}（-90）。</p>
 *
 * <p><b>错误响应规范</b>：Token 缺失 / 无效 / 过期 → HTTP <b>401</b> + {@code G4010}；
 * 响应体为 {@link GatewayResult}，含 {@code traceId}。</p>
 *
 * <p><b>生产安全红线</b>：{@code gateway.biz.auth.enabled=false} 且激活
 * {@code prod/production} profile 时，应用启动直接失败。</p>
 *
 * <p><b>v1.1.3 变更</b>：补 {@code X-User-Org-Code} / {@code X-User-Permissions}
 * 注入；三个分支均先 remove 伪造头再 set 真实值；新增 {@code extractPermissions}。</p>
 *
 * @author ufs-core
 * @version 1.1.3
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final String PROD_PROFILE = "prod";
    private static final String PRODUCTION_PROFILE = "production";

    /** HS256 要求密钥至少 256 bits = 32 字节 */
    private static final int MIN_SECRET_BYTES = 32;

    /** 白名单路径匹配器（AntPathMatcher 默认线程安全，可作为单例使用） */
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final JwtProperties jwtProperties;
    private final GatewayBizProperties bizProperties;
    private final Environment environment;
    private final Tracer tracer;

    /** HS256 签名 Key，由 secret 派生，仅初始化一次 */
    private SecretKey signingKey;

    @PostConstruct
    void init() {
        GatewayBizProperties.Auth auth = bizProperties.getAuth();
        if (!auth.isEnabled()) {
            if (isProdProfileActive()) {
                throw new IllegalStateException(
                        "gateway.biz.auth.enabled=false 禁止在 prod/production profile 下启动");
            }
            log.warn("!!! AUTH DISABLED, ONLY FOR LOCAL TEST !!! "
                            + "gateway.biz.auth.enabled=false, mockUserId={}",
                    auth.getMockUserId());
            // enabled=false 走 bypassAuth 分支，不调用 parseAndVerify，
            // 无需初始化 signingKey；同时避免短 secret 触发 WeakKeyException
            return;
        }
        initSigningKey();
    }

    /**
     * 初始化 HS256 签名 Key，并显式校验 secret 长度。
     */
    private void initSigningKey() {
        String secret = jwtProperties.getSecret();
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT secret 长度必须 >= " + MIN_SECRET_BYTES
                            + " 字节（256 bits），当前长度 = " + secretBytes.length
                            + " 字节。生产环境请从 Nacos Config 注入足够长的 secret。");
        }
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. 白名单：剥离伪造头后放行，不验签
        String path = exchange.getRequest().getURI().getPath();
        if (isWhitelisted(path)) {
            return stripForgedHeadersAndContinue(exchange, chain);
        }

        // 2. 鉴权开关关闭：剥离伪造头 + 注入 mock 用户
        if (!bizProperties.getAuth().isEnabled()) {
            return bypassAuth(exchange, chain);
        }

        // 3. 正常验签
        String authorization = exchange.getRequest().getHeaders()
                .getFirst(GatewayHeaderConstants.AUTHORIZATION);
        if (authorization == null
                || !authorization.startsWith(GatewayConstants.BEARER_PREFIX)
                || authorization.length() <= GatewayConstants.BEARER_PREFIX_LENGTH) {
            return writeError(exchange, GatewayErrorCodeEnum.UNAUTHORIZED);
        }

        String token = authorization.substring(GatewayConstants.BEARER_PREFIX_LENGTH).trim();
        if (token.isEmpty()) {
            return writeError(exchange, GatewayErrorCodeEnum.UNAUTHORIZED);
        }

        try {
            Claims claims = parseAndVerify(token);
            return passThroughAndContinue(exchange, chain, claims);
        } catch (ExpiredJwtException e) {
            log.info("jwt expired, path={}, subject={}", path, safeSubject(e.getClaims()));
            return writeError(exchange, GatewayErrorCodeEnum.UNAUTHORIZED);
        } catch (JwtException | IllegalArgumentException e) {
            log.info("jwt invalid, path={}, reason={}", path, e.getMessage());
            return writeError(exchange, GatewayErrorCodeEnum.UNAUTHORIZED);
        }
    }

    /**
     * 判断请求路径是否命中白名单。
     */
    private boolean isWhitelisted(String path) {
        for (String pattern : bizProperties.getWhitelist()) {
            if (pattern != null && !pattern.isBlank() && PATH_MATCHER.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 白名单放行分支：剥离客户端伪造的用户 Header 后继续链路。
     */
    private Mono<Void> stripForgedHeadersAndContinue(ServerWebExchange exchange,
                                                     GatewayFilterChain chain) {
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewayHeaderConstants.X_USER_ID);
                    headers.remove(GatewayHeaderConstants.X_USER_NAME);
                    headers.remove(GatewayHeaderConstants.X_USER_ROLE);
                    headers.remove(GatewayHeaderConstants.X_USER_ORG_CODE);
                    headers.remove(GatewayHeaderConstants.X_USER_PERMISSIONS);
                })
                .build();
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    /**
     * 鉴权关闭时的放行分支。
     */
    private Mono<Void> bypassAuth(ServerWebExchange exchange, GatewayFilterChain chain) {
        GatewayBizProperties.Auth auth = bizProperties.getAuth();
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewayHeaderConstants.X_USER_ID);
                    headers.remove(GatewayHeaderConstants.X_USER_NAME);
                    headers.remove(GatewayHeaderConstants.X_USER_ROLE);
                    headers.remove(GatewayHeaderConstants.X_USER_ORG_CODE);
                    headers.remove(GatewayHeaderConstants.X_USER_PERMISSIONS);
                    if (StringUtils.hasText(auth.getMockUserId())) {
                        headers.set(GatewayHeaderConstants.X_USER_ID, auth.getMockUserId());
                    }
                    if (StringUtils.hasText(auth.getMockUserName())) {
                        headers.set(GatewayHeaderConstants.X_USER_NAME,
                                URLEncoder.encode(auth.getMockUserName(), StandardCharsets.UTF_8));
                    }
                    if (StringUtils.hasText(auth.getMockUserRole())) {
                        headers.set(GatewayHeaderConstants.X_USER_ROLE, auth.getMockUserRole());
                    }
                    headers.set(GatewayHeaderConstants.X_USER_ORG_CODE,
                            auth.getMockOrgCode() == null ? "" : auth.getMockOrgCode());
                    headers.set(GatewayHeaderConstants.X_USER_PERMISSIONS,
                            auth.getMockPermissions() == null ? "" : auth.getMockPermissions());
                })
                .build();

        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        if (StringUtils.hasText(auth.getMockUserId())) {
            mutatedExchange.getAttributes().put(GatewayConstants.ATTR_USER_ID, auth.getMockUserId());
        }
        return chain.filter(mutatedExchange);
    }

    /**
     * 判断当前是否激活 prod / production profile。
     */
    private boolean isProdProfileActive() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> p.equalsIgnoreCase(PROD_PROFILE)
                        || p.equalsIgnoreCase(PRODUCTION_PROFILE));
    }

    private Claims parseAndVerify(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(jwtProperties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Mono<Void> passThroughAndContinue(ServerWebExchange exchange,
                                              GatewayFilterChain chain,
                                              Claims claims) {
        String userId = resolveString(claims, "userId", claims.getSubject());
        if (userId == null || userId.isBlank()) {
            return writeError(exchange, GatewayErrorCodeEnum.UNAUTHORIZED);
        }
        String userName = resolveString(claims, "userName",
                resolveString(claims, "username", null));
        String roles = resolveRoles(claims);
        String orgCode = claims.get("orgCode", String.class);
        String permissions = extractPermissions(claims);

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewayHeaderConstants.X_USER_ID);
                    headers.remove(GatewayHeaderConstants.X_USER_NAME);
                    headers.remove(GatewayHeaderConstants.X_USER_ROLE);
                    headers.remove(GatewayHeaderConstants.X_USER_ORG_CODE);
                    headers.remove(GatewayHeaderConstants.X_USER_PERMISSIONS);
                    headers.set(GatewayHeaderConstants.X_USER_ID, userId);
                    if (userName != null && !userName.isBlank()) {
                        headers.set(GatewayHeaderConstants.X_USER_NAME,
                                URLEncoder.encode(userName, StandardCharsets.UTF_8));
                    }
                    if (roles != null && !roles.isBlank()) {
                        headers.set(GatewayHeaderConstants.X_USER_ROLE, roles);
                    }
                    headers.set(GatewayHeaderConstants.X_USER_ORG_CODE,
                            orgCode == null ? "" : orgCode);
                    headers.set(GatewayHeaderConstants.X_USER_PERMISSIONS,
                            permissions == null ? "" : permissions);
                })
                .build();

        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        mutatedExchange.getAttributes().put(GatewayConstants.ATTR_USER_ID, userId);
        return chain.filter(mutatedExchange);
    }

    private String resolveString(Claims claims, String primaryKey, String fallback) {
        Object value = claims.get(primaryKey);
        if (value instanceof String s && !s.isBlank()) {
            return s;
        }
        return fallback;
    }

    private String resolveRoles(Claims claims) {
        Object value = claims.get("roles");
        if (value == null) {
            return null;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .map(String::valueOf)
                    .filter(s -> !s.isBlank())
                    .collect(Collectors.joining(GatewayConstants.ROLE_SEPARATOR));
        }
        String s = String.valueOf(value);
        return s.isBlank() ? null : s;
    }

    /**
     * 从 claims 提取 permissions（兼容 string[] / string，逗号拼接）。
     *
     * @param claims JWT claims
     * @return 逗号拼接的权限列表，空时返回 null
     */
    private String extractPermissions(Claims claims) {
        Object raw = claims.get("permissions");
        if (raw == null) {
            return null;
        }
        if (raw instanceof Collection<?> col) {
            return col.stream()
                    .map(String::valueOf)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.joining(","));
        }
        String s = String.valueOf(raw).trim();
        return s.isEmpty() ? null : s;
    }

    private String safeSubject(Claims claims) {
        return claims == null ? "-" : claims.getSubject();
    }

    /**
     * 写鉴权错误响应。
     *
     * <p>HTTP status 由 {@link GatewayErrorCodeEnum#httpStatus()} 决定：
     * {@code G4010 → 401}、{@code G4030 → 403}，其余返回 200。</p>
     */
    private Mono<Void> writeError(ServerWebExchange exchange, GatewayErrorCodeEnum code) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        response.setStatusCode(HttpStatus.valueOf(code.httpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        GatewayResult<Void> body = GatewayResult.error(code, currentTraceId());
        byte[] bytes = JsonUtils.toJson(body).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    /**
     * 获取当前 Span 的 traceId（无 Span 时返回 null）。
     */
    private String currentTraceId() {
        Span span = tracer.currentSpan();
        return span == null ? null : span.context().traceId();
    }

    @Override
    public int getOrder() {
        return FilterOrderConstants.AUTH;
    }
}
