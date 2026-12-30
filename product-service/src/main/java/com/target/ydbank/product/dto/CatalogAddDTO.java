package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品目录新增请求：目录编码全局唯一，上级目录为空即为根目录。
 */
@Data
public class CatalogAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目录编码 */
    @NotBlank(message = "目录编码不能为空")
    @Size(max = 64, message = "目录编码长度不能超过 64")
    private String catalogCode;

    /** 目录名称 */
    @NotBlank(message = "目录名称不能为空")
    @Size(max = 128, message = "目录名称长度不能超过 128")
    private String catalogName;

    /** 上级目录 ID，为空表示根目录 */
    private Long parentId;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
