package com.target.ufs.customer.common;

/**
 * 客户服务 业务消息常量
 */
public final class CustomerMessageConstants {
    private CustomerMessageConstants() {}

    // 客户相关
    public static final String CUSTOMER_NOT_EXIST = "客户不存在";
    public static final String ADD_CUSTOMER_FAILED = "新增客户失败";
    public static final String UPDATE_FAILED_RETRY = "更新失败，可能数据已被修改，请刷新重试";
    public static final String DELETE_FAILED = "删除失败";
    public static final String ID_NOT_FOUND = "未找到该证件对应的客户";
    public static final String ID_DUPLICATE = "该证件类型+证件号已存在，请勿重复创建";
    public static final String ID_USED_BY_OTHER = "该证件类型+证件号已被其他客户使用";

    // 关系相关
    public static final String REL_NOT_EXIST = "关系记录不存在";
    public static final String BIND_FAILED = "绑定失败";
    public static final String UNBIND_FAILED = "解绑失败";
    public static final String AUTH_PERMS_UPDATE_FAILED = "权限更新失败（可能乐观锁冲突，请重试）";
    public static final String DAILY_LIMIT_UPDATE_FAILED = "限额更新失败";
}
