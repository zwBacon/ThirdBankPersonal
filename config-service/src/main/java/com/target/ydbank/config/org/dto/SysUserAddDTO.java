package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 用户新增请求。
 * <p>
 * 依据 R-005：超级管理员可跨机构新增；其他用户仅限与操作人同机构同部门的系统管理岗用户新增，
 * 机构与部门由服务端锁定为操作人所属。岗位角色由岗位自动带出，初始口令由服务端按配置生成。
 */
@Data
public class SysUserAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户名，全局唯一，登录名 */
    @NotBlank(message = "用户名不能为空")
    @Size(max = 64, message = "用户名长度不能超过 64")
    private String username;

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名长度不能超过 64")
    private String realName;

    /** 所属机构 ID，仅超级管理员可指定 */
    @NotNull(message = "所属机构不能为空")
    private Long orgId;

    /** 所属部门 ID，仅超级管理员可指定 */
    @NotNull(message = "所属部门不能为空")
    private Long deptId;

    /** 所属岗位 ID，岗位角色由该岗位自动带出 */
    @NotNull(message = "所属岗位不能为空")
    private Long positionId;

    /** 附加角色 ID，可多选 */
    private List<Long> extraRoleIds;

    /** 手机号 */
    @Size(max = 20, message = "手机号长度不能超过 20")
    private String mobile;

    /** 邮箱 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过 128")
    private String email;

    /** 联系电话 */
    @Size(max = 32, message = "联系电话长度不能超过 32")
    private String phone;

    /** 地址 */
    @Size(max = 255, message = "地址长度不能超过 255")
    private String address;

    /** 头像地址 */
    @Size(max = 255, message = "头像地址长度不能超过 255")
    private String avatar;

    /** 审批资格开关：1-具备 / 0-不具备 */
    @Min(value = 0, message = "审批资格开关只能为 0 或 1")
    @Max(value = 1, message = "审批资格开关只能为 0 或 1")
    private Integer approvalEnabled;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
