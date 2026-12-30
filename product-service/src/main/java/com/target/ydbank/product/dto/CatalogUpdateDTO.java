package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品目录修改请求：目录编码与上级目录创建后不可修改，避免目录树与产品归类被破坏。
 */
@Data
public class CatalogUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目录名称 */
    @NotBlank(message = "目录名称不能为空")
    @Size(max = 128, message = "目录名称长度不能超过 128")
    private String catalogName;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    private Integer version;
}
