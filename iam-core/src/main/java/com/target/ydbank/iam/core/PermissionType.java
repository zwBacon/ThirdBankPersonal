package com.target.ydbank.iam.core;

/**
 * 权限类型，对应 sys_permission.perm_type。
 * <p>
 * 依据《配置中心 · 菜单权限》9.2：权限类型为增/删/改/查/交易/文件/其他。
 */
public enum PermissionType {

    /** 新增 */
    CREATE,

    /** 删除 */
    DELETE,

    /** 修改 */
    UPDATE,

    /** 查询 */
    QUERY,

    /** 交易 */
    TRADE,

    /** 文件 */
    FILE,

    /** 其他 */
    OTHER
}
