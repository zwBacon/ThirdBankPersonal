package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品附件类型新增请求。
 * <p>
 * 附件属性依据《产品中心》11.2：附件编码、名称、是否必需、是否可生成、排序；
 * 可生成附件须绑定文档模板，仅可上传的附件不绑定模板。
 */
@Data
public class AttachTypeAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    @NotNull(message = "产品类型 ID 不能为空")
    private Long prodTypeId;

    /** 附件编码，同产品类型内唯一 */
    @NotBlank(message = "附件编码不能为空")
    @Size(max = 64, message = "附件编码长度不能超过 64")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]*$", message = "附件编码须以字母开头，仅含字母、数字与下划线")
    private String attachCode;

    /** 附件名称 */
    @NotBlank(message = "附件名称不能为空")
    @Size(max = 128, message = "附件名称长度不能超过 128")
    private String attachName;

    /** 是否必需：1-必需 / 0-可选 */
    @Min(value = 0, message = "是否必需只能为 0 或 1")
    @Max(value = 1, message = "是否必需只能为 0 或 1")
    private Integer requiredFlag;

    /** 是否可生成：1-可生成 / 0-仅可上传 */
    @Min(value = 0, message = "是否可生成只能为 0 或 1")
    @Max(value = 1, message = "是否可生成只能为 0 或 1")
    private Integer generableFlag;

    /** 绑定的文档模板 ID，可生成附件使用 */
    private Long docTemplateId;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
