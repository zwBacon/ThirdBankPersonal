package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 岗位视图对象。
 */
@Data
public class SysPositionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 岗位 ID */
    private Long id;

    /** 岗位编码 */
    private String positionCode;

    /** 岗位名称 */
    private String positionName;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属机构名称 */
    private String orgName;

    /** 所属部门 ID */
    private Long deptId;

    /** 所属部门名称 */
    private String deptName;

    /** 岗位角色 ID */
    private Long roleId;

    /** 岗位角色编码 */
    private String roleCode;

    /** 岗位角色名称 */
    private String roleName;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
