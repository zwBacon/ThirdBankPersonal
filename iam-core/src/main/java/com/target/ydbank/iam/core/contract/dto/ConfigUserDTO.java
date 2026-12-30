package com.target.ydbank.iam.core.contract.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 配置中心用户契约对象：iam-service 经 Feign 获取的登录与授权要素。
 * <p>
 * 依据《安全与认证》7.1、7.3、7.6：登录需要密码哈希、首登标志、角色与模块范围。
 * <b>本对象含密码哈希，仅限服务间内部调用使用，禁止在对外接口中返回。</b>
 */
@Data
public class ConfigUserDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 ID */
    private Long userId;

    /** 用户名，登录名 */
    private String username;

    /** 姓名 */
    private String realName;

    /** BCrypt 密码哈希，仅用于登录比对与改密校验，禁止回显 */
    private String passwordHash;

    /** 首登标志：true-须先改密（仅可访问改密接口）/ false-已完成首登 */
    private Boolean firstLogin;

    /** 账号状态：ENABLED / DISABLED */
    private String status;

    /** 是否超级管理员，由用户属性判定，禁止以用户名字符串判定 */
    private Boolean superAdmin;

    /** 角色编码集合：岗位角色与附加角色的并集，首个为令牌主角色 */
    private List<String> roleCodes;

    /** 可管理模块范围 */
    private List<String> moduleScopes;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属部门 ID */
    private Long deptId;

    /** 所属岗位 ID */
    private Long positionId;

    /** 手机号 */
    private String mobile;

    /** 邮箱 */
    private String email;

    /** 头像地址 */
    private String avatar;
}
