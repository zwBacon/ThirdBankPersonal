package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品类型修改请求。
 * <p>
 * 产品类型编码与产品大类创建后不可修改：编码被产品 {@code prod_type_code} 快照引用，
 * 大类决定启停策略与字段结构，请求中的 {@code prodTypeCode}、{@code category} 仅用于回显；
 * 启停走独立接口，不在修改中处理。
 */
@Data
public class ProdTypeUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品类型编码，仅回显，服务端忽略 */
    private String prodTypeCode;

    /** 产品类型名称 */
    @NotBlank(message = "产品类型名称不能为空")
    @Size(max = 128, message = "产品类型名称长度不能超过 128")
    private String prodTypeName;

    /** 产品大类，仅回显，服务端忽略 */
    private String category;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
