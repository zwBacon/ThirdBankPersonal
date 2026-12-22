package com.target.ufs.product.config.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等键注解（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.13）。
 *
 * <p>标注在"创建 / 冻结 / 占用 / 提交"类方法上；{@code IdempotencyAspect} 拦截后：</p>
 * <ol>
 *   <li>读请求头 {@code Idempotency-Key}；缺失则正常执行（不防重）</li>
 *   <li>命中 Redis → 返回首次响应 + 响应头 {@code Idempotent-Replayed: true}（P0-3 裁决）</li>
 *   <li>未命中 → 执行 + 写 Redis（TTL 由 {@code product.biz.idempotency-ttl} 配置，默认 300s）</li>
 * </ol>
 *
 * <p><b>适用接口清单</b>（PRODUCT_BACKEND v2.0.1 §3.13 约 15 个）：</p>
 * <ul>
 *   <li>#6 {@code POST /products}</li>
 *   <li>#9 {@code POST /products/{id}/copy}</li>
 *   <li>#10 {@code POST /products/{id}/save-as-template}</li>
 *   <li>#11 {@code POST /products/batch-shelf}</li>
 *   <li>#12 {@code POST /products/batch-delete}</li>
 *   <li>#16 {@code POST /products/{id}/submit}</li>
 *   <li>#24 {@code GET /products/next-code?reserve=true}（GET 但预占有幂等要求）</li>
 *   <li>#57 / #66 / #70 / #71 / #72 / #127 / #130 / #144 ...（其余见清单）</li>
 * </ul>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
}
