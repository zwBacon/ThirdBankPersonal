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
 * 产品字段定义新增请求。
 * <p>
 * 字段属性依据《产品中心》11.2：字段编码、名称、数据类型、所属阶段、所属分组、
 * 是否必填、校验规则、字典来源、联动规则、排序。
 * 新增即生成新的字段定义版本，产品创建时快照版本（R-024）。
 */
@Data
public class FieldDefAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    @NotNull(message = "产品类型 ID 不能为空")
    private Long prodTypeId;

    /** 字段编码，同类型同版本内唯一 */
    @NotBlank(message = "字段编码不能为空")
    @Size(max = 64, message = "字段编码长度不能超过 64")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]*$", message = "字段编码须以字母开头，仅含字母、数字与下划线")
    private String fieldCode;

    /** 字段名称 */
    @NotBlank(message = "字段名称不能为空")
    @Size(max = 128, message = "字段名称长度不能超过 128")
    private String fieldName;

    /** 数据类型：STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT */
    @NotBlank(message = "数据类型不能为空")
    @Pattern(regexp = "STRING|NUMBER|AMOUNT|RATE|DATE|BOOLEAN|DICT",
            message = "数据类型只能为 STRING、NUMBER、AMOUNT、RATE、DATE、BOOLEAN 或 DICT")
    private String dataType;

    /** 所属阶段：DECLARE-申报 / ISSUE-发行 */
    @NotBlank(message = "所属阶段不能为空")
    @Pattern(regexp = "DECLARE|ISSUE", message = "所属阶段只能为 DECLARE 或 ISSUE")
    private String stage;

    /** 所属分组，对应表单分组标题 */
    @Size(max = 64, message = "所属分组长度不能超过 64")
    private String groupName;

    /** 是否必填：1-必填 / 0-非必填 */
    @Min(value = 0, message = "是否必填只能为 0 或 1")
    @Max(value = 1, message = "是否必填只能为 0 或 1")
    private Integer requiredFlag;

    /** 校验规则，如长度、范围、正则 */
    @Size(max = 500, message = "校验规则长度不能超过 500")
    private String validateRule;

    /** 字典来源编码，数据类型为 DICT 时必填 */
    @Size(max = 64, message = "字典来源编码长度不能超过 64")
    private String dictTypeCode;

    /** 联动规则，JSON 或表达式 */
    @Size(max = 500, message = "联动规则长度不能超过 500")
    private String linkRule;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
