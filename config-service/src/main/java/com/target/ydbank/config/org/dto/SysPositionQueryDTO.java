package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 岗位查询条件：支持机构与部门组合筛选。
 */
@Data
public class SysPositionQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属机构 ID */
    private Long orgId;

    /** 所属部门 ID */
    private Long deptId;

    /** 岗位编码，模糊匹配 */
    @Size(max = 64, message = "岗位编码长度不能超过 64")
    private String positionCode;

    /** 岗位名称，模糊匹配 */
    @Size(max = 128, message = "岗位名称长度不能超过 128")
    private String positionName;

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
