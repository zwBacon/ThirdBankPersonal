package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 部门视图对象。
 */
@Data
public class SysDeptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 部门 ID */
    private Long id;

    /** 部门编码 */
    private String deptCode;

    /** 部门名称 */
    private String deptName;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属机构名称 */
    private String orgName;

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
