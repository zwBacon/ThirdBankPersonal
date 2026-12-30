package com.target.ydbank.config.org.enums;

/**
 * 组织实体状态：停用即不可再被引用，状态流转必须使用条件更新。
 */
public enum OrgStatus {

    /** 启用 */
    ENABLED,

    /** 停用 */
    DISABLED
}
