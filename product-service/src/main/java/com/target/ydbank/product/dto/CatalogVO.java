package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 产品目录视图对象，按树形返回时携带下级目录。
 */
@Data
public class CatalogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目录 ID */
    private Long id;

    /** 目录编码 */
    private String catalogCode;

    /** 目录名称 */
    private String catalogName;

    /** 上级目录 ID */
    private Long parentId;

    /** 目录层级路径 */
    private String catalogPath;

    /** 目录层级 */
    private Integer catalogLevel;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 下级目录 */
    private List<CatalogVO> children;
}
