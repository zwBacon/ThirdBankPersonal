package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 机构新增请求。
 * <p>
 * 机构代码全局唯一，创建后不可修改；内部机构可指定上级机构，外部机构平铺无上级。
 */
@Data
public class SysOrgAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构代码，全局唯一，停用后不可复用 */
    @NotBlank(message = "机构代码不能为空")
    @Size(max = 64, message = "机构代码长度不能超过 64")
    private String orgCode;

    /** 机构名称 */
    @NotBlank(message = "机构名称不能为空")
    @Size(max = 128, message = "机构名称长度不能超过 128")
    private String orgName;

    /** 机构类型：INTERNAL-内部 / EXTERNAL-外部 */
    @NotBlank(message = "机构类型不能为空")
    @Pattern(regexp = "INTERNAL|EXTERNAL", message = "机构类型只能为 INTERNAL 或 EXTERNAL")
    private String orgType;

    /** 上级机构 ID，仅内部机构可指定；为空表示根机构 */
    private Long parentId;

    /** 排序号 */
    private Integer sortNo;

    /** 联系人，外部机构补充 */
    @Size(max = 64, message = "联系人长度不能超过 64")
    private String contactName;

    /** 联系电话，外部机构补充 */
    @Size(max = 32, message = "联系电话长度不能超过 32")
    private String contactPhone;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
