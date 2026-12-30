package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 角色授权请求：页面可见、接口权限、模块范围三部分整体提交。
 * <p>
 * 接口权限以权限码为原子单位，重复权限码按一处授予（R-010）。
 */
@Data
public class SysRoleGrantDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页面可见：勾选的菜单 ID，按「模块 → 菜单 → 页面」多级树勾选 */
    private List<Long> menuIds;

    /** 接口权限：勾选的权限码 */
    private List<@Size(max = 128, message = "权限码长度不能超过 128") String> permissionCodes;

    /** 模块范围：勾选的模块编码 */
    private List<@Size(max = 32, message = "模块编码长度不能超过 32") String> moduleCodes;
}
