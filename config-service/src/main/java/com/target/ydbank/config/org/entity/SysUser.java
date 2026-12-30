package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户，对应 sys_user：全系统业务人员台账，必须四要素齐全（机构、部门、岗位、岗位角色）。
 * <p>
 * 依据《配置中心 · 组织结构》8.5、《附录 C》R-005、R-007、R-008。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户名，全局唯一，登录名 */
    private String username;

    /** BCrypt 密码哈希，任何接口禁止回显 */
    private String password;

    /** 姓名 */
    private String realName;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属部门 ID */
    private Long deptId;

    /** 所属岗位 ID */
    private Long positionId;

    /** 岗位角色 ID，由所属岗位自动带出 */
    private Long roleId;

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

    /** 首登标志：1-首次登录须改密 / 0-已完成首登 */
    private Integer firstLoginFlag;

    /** 审批资格开关：1-具备审批资格 / 0-不具备 */
    private Integer approvalEnabled;

    /** 是否超级管理员：1-是（按属性判定，禁止以用户名字符串判定）/ 0-否 */
    private Integer superAdminFlag;

    /** 最近登录时间 */
    private LocalDateTime lastLoginTime;

    /** 最近一次密码修改时间 */
    private LocalDateTime passwordUpdateTime;

    /** 备注 */
    private String remark;
}
