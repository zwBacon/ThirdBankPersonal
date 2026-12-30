package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 岗位，对应 sys_position：归属部门，必须绑定一个岗位角色。
 * <p>
 * 依据《配置中心 · 组织结构》8.3、《附录 C》R-003、R-004。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_position")
public class SysPosition extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 岗位编码，全局唯一 */
    private String positionCode;

    /** 岗位名称，同一部门内唯一 */
    private String positionName;

    /** 所属机构 ID，由部门带出 */
    private Long orgId;

    /** 所属部门 ID */
    private Long deptId;

    /** 岗位角色 ID，岗位必须绑定一个角色 */
    private Long roleId;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
