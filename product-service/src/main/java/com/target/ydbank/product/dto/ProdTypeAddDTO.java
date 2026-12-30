package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品类型新增请求。
 * <p>
 * 产品类型编码全局唯一；产品大类创建后不可修改，DEPOSIT 默认启用，
 * FINANCE 仅保留结构、创建即停用（《产品中心》11.2 第一阶段不启用理财类）。
 */
@Data
public class ProdTypeAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品类型编码，全局唯一 */
    @NotBlank(message = "产品类型编码不能为空")
    @Size(max = 64, message = "产品类型编码长度不能超过 64")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]*$", message = "产品类型编码须以字母开头，仅含字母、数字与下划线")
    private String prodTypeCode;

    /** 产品类型名称 */
    @NotBlank(message = "产品类型名称不能为空")
    @Size(max = 128, message = "产品类型名称长度不能超过 128")
    private String prodTypeName;

    /** 产品大类：DEPOSIT-存款 / FINANCE-理财 */
    @NotBlank(message = "产品大类不能为空")
    @Pattern(regexp = "DEPOSIT|FINANCE", message = "产品大类只能为 DEPOSIT 或 FINANCE")
    private String category;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
