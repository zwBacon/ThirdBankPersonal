package com.target.ydbank.iam.core;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限标记，标注在需要接口权限校验的方法上。
 * <p>
 * 依据《配置中心 · 菜单权限》9.2：后端接口标注权限注解（权限码、名称、类型、所属页面），
 * 服务启动时扫描并自动注册入库；权限码由代码定义，不可修改。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Permission {

    /** 权限码，全局唯一，由代码定义 */
    String code();

    /** 权限名称 */
    String name();

    /** 权限类型 */
    PermissionType type();

    /** 所属页面菜单编码，未归类为空 */
    String page() default "";
}
