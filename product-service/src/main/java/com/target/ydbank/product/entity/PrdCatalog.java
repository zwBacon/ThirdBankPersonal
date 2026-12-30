package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品目录，对应 prd_catalog：自关联树，用于产品归类与台账筛选。
 * <p>
 * 依据《附录 A.3》、《产品中心》11.2、11.3。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_catalog")
public class PrdCatalog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 目录编码，全局唯一 */
    private String catalogCode;

    /** 目录名称 */
    private String catalogName;

    /** 上级目录 ID，顶级为空 */
    private Long parentId;

    /** 目录层级路径，形如 /1/2/3 */
    private String catalogPath;

    /** 目录层级，根节点为 1 */
    private Integer catalogLevel;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
