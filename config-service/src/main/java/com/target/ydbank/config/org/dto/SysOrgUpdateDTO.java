package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 机构修改请求。
 * <p>
 * 机构代码创建后不可修改，请求中的 {@code orgCode} 仅用于回显，服务端忽略该字段（R-001）；
 * 状态变更走独立的启用/停用接口，不在修改中处理。
 */
@Data
public class SysOrgUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构代码，仅回显，服务端忽略 */
    private String orgCode;

    /** 机构名称 */
    @NotBlank(message = "机构名称不能为空")
    @Size(max = 128, message = "机构名称长度不能超过 128")
    private String orgName;

    /** 机构类型：创建后不可修改 */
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

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
