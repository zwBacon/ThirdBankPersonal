package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构，对应 sys_org：内部机构树形分级，外部机构平铺无上级。
 * <p>
 * 依据《配置中心 · 组织结构》8.1、《附录 C》R-001、R-004。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_org")
public class SysOrg extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 机构代码，全局唯一，创建后不可修改，停用后不可复用 */
    private String orgCode;

    /** 机构名称 */
    private String orgName;

    /** 机构类型：INTERNAL-内部 / EXTERNAL-外部 */
    private String orgType;

    /** 上级机构 ID，仅内部机构有值；外部机构为空 */
    private Long parentId;

    /** 机构层级路径，形如 /1/2/3，用于树形查询 */
    private String orgPath;

    /** 机构层级，根节点为 1，自动计算 */
    private Integer orgLevel;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 联系人，外部机构补充 */
    private String contactName;

    /** 联系电话，外部机构补充 */
    private String contactPhone;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
