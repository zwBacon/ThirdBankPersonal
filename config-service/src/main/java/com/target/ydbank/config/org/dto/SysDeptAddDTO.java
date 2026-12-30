package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 部门新增请求。
 * <p>
 * 部门归属内部机构，机构与部门一对多；不同机构可同名部门（R-002）。
 */
@Data
public class SysDeptAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 部门编码，全局唯一 */
    @NotBlank(message = "部门编码不能为空")
    @Size(max = 64, message = "部门编码长度不能超过 64")
    private String deptCode;

    /** 部门名称，同一机构内唯一 */
    @NotBlank(message = "部门名称不能为空")
    @Size(max = 128, message = "部门名称长度不能超过 128")
    private String deptName;

    /** 所属机构 ID，仅内部机构可建部门 */
    @NotNull(message = "所属机构不能为空")
    private Long orgId;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
