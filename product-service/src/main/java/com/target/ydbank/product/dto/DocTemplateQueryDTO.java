package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板分页查询条件。
 */
@Data
public class DocTemplateQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 关键字，按模板编码或名称模糊匹配 */
    @Size(max = 128, message = "关键字长度不能超过 128")
    private String keyword;

    /** 模板类型：GENERATABLE-可生成 / FIXED-固定文件 */
    @Pattern(regexp = "GENERATABLE|FIXED", message = "模板类型只能为 GENERATABLE 或 FIXED")
    private String templateType;

    /** 所属产品类型 ID */
    private Long prodTypeId;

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
