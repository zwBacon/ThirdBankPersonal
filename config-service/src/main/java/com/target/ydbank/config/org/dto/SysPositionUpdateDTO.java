package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 岗位修改请求，状态变更走独立的启用/停用接口。
 */
@Data
public class SysPositionUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 岗位编码，全局唯一 */
    @NotBlank(message = "岗位编码不能为空")
    @Size(max = 64, message = "岗位编码长度不能超过 64")
    private String positionCode;

    /** 岗位名称，同一部门内唯一 */
    @NotBlank(message = "岗位名称不能为空")
    @Size(max = 128, message = "岗位名称长度不能超过 128")
    private String positionName;

    /** 所属机构 ID 仅用于回显，服务端按所属部门带出并忽略传入值 */
    private Long orgId;

    /** 所属部门 ID */
    @NotNull(message = "所属部门不能为空")
    private Long deptId;

    /** 岗位角色 ID，必须绑定一个角色 */
    @NotNull(message = "岗位角色不能为空")
    private Long roleId;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
