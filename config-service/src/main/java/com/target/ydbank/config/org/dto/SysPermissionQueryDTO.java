package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 权限资源查询条件。
 */
@Data
public class SysPermissionQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码 */
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 权限码，模糊匹配 */
    @Size(max = 128, message = "权限码长度不能超过 128")
    private String permCode;

    /** 权限名称，模糊匹配 */
    @Size(max = 128, message = "权限名称长度不能超过 128")
    private String permName;

    /** 权限类型：CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER */
    @Pattern(regexp = "CREATE|DELETE|UPDATE|QUERY|TRADE|FILE|OTHER", message = "权限类型取值非法")
    private String permType;

    /** 权限分组，空值表示未分组待归类 */
    @Size(max = 128, message = "权限分组长度不能超过 128")
    private String groupName;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能为 ENABLED 或 DISABLED")
    private String status;

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码不能小于 1")
    private Long pageNum = 1L;

    /** 每页条数 */
    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Long pageSize = 20L;
}
