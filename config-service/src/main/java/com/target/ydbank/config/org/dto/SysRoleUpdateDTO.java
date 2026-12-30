package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色修改请求：角色编码创建后不可修改，请求中的 {@code roleCode} 仅用于回显，服务端忽略。
 */
@Data
public class SysRoleUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色编码，仅回显，服务端忽略 */
    private String roleCode;

    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 128, message = "角色名称长度不能超过 128")
    private String roleName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
