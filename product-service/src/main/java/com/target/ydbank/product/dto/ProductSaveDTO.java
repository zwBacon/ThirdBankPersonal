package com.target.ydbank.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 产品申报保存请求：草稿可反复保存与续写，字段必填校验仅在提交审批时执行。
 * <p>
 * 依据《产品中心》11.4、《附录 C》R-023：产品类型创建后不可修改（请求值在修改时忽略）；
 * 产品代码在草稿态可修改、提交后锁定、删除不释放。产品名称与产品代码为主表必填列，
 * 其余申报字段允许草稿态为空。
 */
@Data
public class ProductSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品类型 ID，新增必填，修改时忽略 */
    private Long prodTypeId;

    /** 产品代码，草稿态可修改 */
    @NotBlank(message = "产品代码不能为空")
    @Size(max = 64, message = "产品代码长度不能超过 64")
    private String prodCode;

    /** 产品名称 */
    @NotBlank(message = "产品名称不能为空")
    @Size(max = 128, message = "产品名称长度不能超过 128")
    private String prodName;

    /** 所属产品目录 ID */
    private Long catalogId;

    /** 币种，缺省 CNY */
    @Size(max = 8, message = "币种长度不能超过 8")
    private String currency;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号，修改时传入 */
    private Integer version;

    /** 申报要素字段值清单 */
    @Valid
    @Size(max = 200, message = "字段值数量不能超过 200")
    private List<ProductFieldValueDTO> fields;
}
