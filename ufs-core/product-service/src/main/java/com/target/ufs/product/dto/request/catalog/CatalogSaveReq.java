package com.target.ufs.product.dto.request.catalog;

import lombok.Data;

@Data
public class CatalogSaveReq {

    private String catalogCode;
    private String catalogName;
    private String parentId;
    private String sortOrder;
    /** DEPOSIT / LOAN / WEALTH / ALL */
    private String businessLine;
    private String enabledFlag;

    /* ==================== 映射字段（v2.1 新增） ==================== */
    /** 映射产品类型；映射至 PRODUCT_TYPE 字典 */
    private String productTypeMapping;
    /** 映射产品大类；映射至 PRODUCT_CATEGORY 字典 */
    private String majorCategory;
    /** 映射产品子类；与 productTypeMapping 联动 */
    private String subCategory;
}
