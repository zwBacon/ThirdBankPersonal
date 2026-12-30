package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户视图对象：不含密码，密码任何接口均不可回显（R-007）。
 */
@Data
public class SysUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 ID */
    private Long id;

    /** 用户名 */
    private String username;

    /** 姓名 */
    private String realName;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属机构名称 */
    private String orgName;

    /** 所属部门 ID */
    private Long deptId;

    /** 所属部门名称 */
    private String deptName;

    /** 所属岗位 ID */
    private Long positionId;

    /** 所属岗位名称 */
    private String positionName;

    /** 岗位角色 ID */
    private Long roleId;

    /** 岗位角色名称 */
    private String roleName;

    /** 附加角色 ID */
    private List<Long> extraRoleIds;

    /** 附加角色名称 */
    private List<String> extraRoleNames;

    /** 手机号 */
    private String mobile;

    /** 邮箱 */
    private String email;

    /** 联系电话 */
    private String phone;

    /** 地址 */
    private String address;

    /** 头像地址 */
    private String avatar;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 首登标志：1-须先改密 / 0-已完成首登 */
    private Integer firstLoginFlag;

    /** 审批资格开关：1-具备 / 0-不具备 */
    private Integer approvalEnabled;

    /** 是否超级管理员：1-是 / 0-否 */
    private Integer superAdminFlag;

    /** 最近登录时间 */
    private LocalDateTime lastLoginTime;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
