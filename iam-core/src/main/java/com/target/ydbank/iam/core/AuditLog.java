package com.target.ydbank.iam.core;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 审计日志标记，标注在需要记录全局审计的方法上。
 * <p>
 * 审计数据只增不改不删，记录操作人、时间、模块、操作类型、目标对象、变更前后值。
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    /** 操作类型，如 CREATE / UPDATE / DELETE / GRANT / APPROVE */
    String action();

    /** 业务类型，如 PRODUCT_ELEMENT / APPROVAL_TASK */
    String bizType() default "";

    /** 目标对象类型，如 prd_product */
    String targetType() default "";

    /** 描述 */
    String description() default "";

    /** 是否记录请求参数 */
    boolean logParams() default true;

    /** 是否记录返回结果 */
    boolean logResult() default false;
}
