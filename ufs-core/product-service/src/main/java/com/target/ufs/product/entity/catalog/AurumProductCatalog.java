package com.target.ufs.product.entity.catalog;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品目录（全行统一分类树，aurum_product_catalog）。
 */
@Data
@TableName("aurum_product_catalog")
public class AurumProductCatalog implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String catalogCode;
    private String catalogName;
    /** 父节点 ID，0 表示根节点 */
    private String parentId;
    private String sortOrder;
    private Integer level;
    private String leafFlag;
    /** DEPOSIT / LOAN / WEALTH / ALL */
    private String businessLine;
    private String enabledFlag;

    /* ==================== 映射字段（v2.1 新增，DDL 已存在） ==================== */
    /** 映射产品类型；映射至 PRODUCT_TYPE 字典 */
    private String productTypeMapping;
    /** 映射产品大类；映射至 PRODUCT_CATEGORY 字典 */
    private String majorCategory;
    /** 映射产品子类；与 productTypeMapping 联动 */
    private String subCategory;
    /** 节点全路径，如 存款/定期存款/整存整取（当前不填值，动态计算由 Service 提供） */
    private String nodePath;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
