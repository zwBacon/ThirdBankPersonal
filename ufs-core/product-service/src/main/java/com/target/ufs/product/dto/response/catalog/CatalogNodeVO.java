package com.target.ufs.product.dto.response.catalog;

import com.target.ufs.product.entity.catalog.AurumProductCatalog;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 目录树节点：Catalog + children + 映射 + 派生字段。
 */
@Data
public class CatalogNodeVO {

    private Long id;
    private String catalogCode;
    private String catalogName;
    private String parentId;
    private String sortOrder;
    private Integer level;
    private String leafFlag;
    private String businessLine;
    private String enabledFlag;
    private Integer version;

    /* ==================== 映射字段（v2.1 新增） ==================== */
    private String productTypeMapping;
    private String majorCategory;
    private String subCategory;
    private String nodePath;

    /* ==================== 派生字段（后端计算，只读） ==================== */
    /** 映射是否完整：4 个映射字段（3 个映射 + 条线）均非空 */
    private Boolean mappingComplete;
    /** 已挂载产品数 */
    private Integer productCount;
    /** 是否有子节点（tree 场景使用；page/detail 场景可为 null） */
    private Boolean hasChildren;

    private List<CatalogNodeVO> children = new ArrayList<>();

    public static CatalogNodeVO of(AurumProductCatalog c) {
        CatalogNodeVO vo = new CatalogNodeVO();
        vo.setId(c.getId());
        vo.setCatalogCode(c.getCatalogCode());
        vo.setCatalogName(c.getCatalogName());
        vo.setParentId(c.getParentId());
        vo.setSortOrder(c.getSortOrder());
        vo.setLevel(c.getLevel());
        vo.setLeafFlag(c.getLeafFlag());
        vo.setBusinessLine(c.getBusinessLine());
        vo.setEnabledFlag(c.getEnabledFlag());
        vo.setVersion(c.getVersion());
        // 映射
        vo.setProductTypeMapping(c.getProductTypeMapping());
        vo.setMajorCategory(c.getMajorCategory());
        vo.setSubCategory(c.getSubCategory());
        vo.setNodePath(c.getNodePath());
        return vo;
    }
}
