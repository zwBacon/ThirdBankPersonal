package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部门，对应 sys_dept：归属内部机构，机构与部门一对多。
 * <p>
 * 依据《配置中心 · 组织结构》8.2、《附录 C》R-002、R-004。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept")
public class SysDept extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 部门编码，全局唯一 */
    private String deptCode;

    /** 部门名称，同一机构内唯一 */
    private String deptName;

    /** 所属机构 ID，仅内部机构可建部门 */
    private Long orgId;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
