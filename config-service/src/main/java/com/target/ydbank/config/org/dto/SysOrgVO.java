package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 机构视图对象，内部树形查询时通过 {@code children} 组装层级。
 */
@Data
public class SysOrgVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构 ID */
    private Long id;

    /** 机构代码 */
    private String orgCode;

    /** 机构名称 */
    private String orgName;

    /** 机构类型：INTERNAL-内部 / EXTERNAL-外部 */
    private String orgType;

    /** 上级机构 ID */
    private Long parentId;

    /** 上级机构名称 */
    private String parentName;

    /** 机构层级路径 */
    private String orgPath;

    /** 机构层级 */
    private Integer orgLevel;

    /** 排序号 */
    private Integer sortNo;

    /** 联系人，外部机构补充 */
    private String contactName;

    /** 联系电话，外部机构补充 */
    private String contactPhone;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 下级机构，仅树形查询填充 */
    private List<SysOrgVO> children;
}
