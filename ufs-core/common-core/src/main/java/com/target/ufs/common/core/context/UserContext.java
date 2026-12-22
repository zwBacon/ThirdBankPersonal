package com.target.ufs.common.core.context;

/**
 * 操作人上下文接口（C15，core 只定义契约，starter 提供 {@code UserContextImpl}）。
 *
 * <p><b>业务代码只依赖本接口</b>，不直接依赖具体实现，便于单测 mock 与未来多实现。</p>
 *
 * <p><b>数据来源</b>（由 starter 实现约定）：</p>
 * <ol>
 *   <li>请求上下文  网关透传 header（{@code X-User-Id / X-User-Name / X-User-Role}）</li>
 *   <li>无请求上下文（定时任务 / 单测 / {@code @Async} 未传递）/ header 缺失 → 回退配置默认值</li>
 * </ol>
 *
 * @author ufs-core
 */
public interface UserContext {

    /**
     * 数字型操作人 ID（{@link Long}）。
     *
     * @return 操作人 ID；无上下文时回退默认值
     */
    Long getOperatorId();

    /**
     * 字符串型操作人 ID（审计字段用）。
     *
     * @return 操作人 ID 字符串；无上下文时回退默认值
     */
    String getOperatorIdStr();

    /**
     * 操作人姓名（已解码 {@code X-User-Name}）。
     *
     * @return 操作人姓名；无上下文时回退默认值
     */
    String getOperatorName();

    /**
     * 操作人角色（{@code X-User-Role} 原样逗号串）。
     *
     * @return 角色串；无上下文时回退默认值
     */
    String getOperatorRole();


    /**
     * 当前用户归属机构编码（{@code X-User-Org-Code}）。
     *
     * @return 机构编码；缺失返回 {@code null}
     */
    String getOrgCode();

    /**
     * 是否拥有指定权限（{@code X-User-Permissions} 逗号分隔）。
     *
     * @param permissionCode 权限码（如 {@code product:view:cross-org}）
     * @return {@code true} 拥有
     */
    boolean hasPermission(String permissionCode);
}
