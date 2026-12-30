package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 机构引用关系：查询哪些部门、用户与产品引用了该机构。
 * <p>
 * 依据《配置中心 · 组织结构》8.1：已被部门、用户或产品引用的机构不可删除，仅可停用。
 */
@Data
public class SysOrgReferenceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构 ID */
    private Long orgId;

    /** 引用该机构的部门 */
    private List<SysOrgReferenceItemVO> depts;

    /** 引用该机构的用户 */
    private List<SysOrgReferenceItemVO> users;

    /** 引用该机构的产品 */
    private List<SysOrgReferenceItemVO> products;
}
