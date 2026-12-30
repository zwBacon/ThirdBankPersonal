package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 机构查询条件：内部树形查询与外部列表查询共用。
 */
@Data
public class SysOrgQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 树形查询的根机构 ID，为空表示查询全部内部机构 */
    private Long rootId;

    /** 上级机构 ID */
    private Long parentId;

    /** 机构代码，模糊匹配 */
    @Size(max = 64, message = "机构代码长度不能超过 64")
    private String orgCode;

    /** 机构名称，模糊匹配 */
    @Size(max = 128, message = "机构名称长度不能超过 128")
    private String orgName;

    /** 机构类型：INTERNAL-内部 / EXTERNAL-外部 */
    @Pattern(regexp = "INTERNAL|EXTERNAL", message = "机构类型只能为 INTERNAL 或 EXTERNAL")
    private String orgType;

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
