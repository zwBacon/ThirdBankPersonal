package com.target.ufs.product.service.catalog;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.catalog.CatalogSaveReq;
import com.target.ufs.product.dto.response.catalog.CatalogNodeVO;
import com.target.ufs.product.entity.catalog.AurumProductCatalog;

import java.util.List;
import java.util.Set;

public interface ProductCatalogService {

    /** 目录树（可按映射产品类型过滤） */
    List<CatalogNodeVO> tree(String productType);

    /** 分页查询（行含派生字段） */
    Page<CatalogNodeVO> page(Integer pageNum, Integer pageSize,
                             String parentId, String keyword, String businessLine,
                             String productType);

    /** 单节点详情（含派生字段） */
    CatalogNodeVO detail(Long id);

    Long create(CatalogSaveReq req, Long operatorId);

    void update(Long id, CatalogSaveReq req, Long operatorId);

    void delete(Long id);

    /** 目录存在、启用、叶子节点、映射完整（创建产品守卫） */
    AurumProductCatalog requireLeafEnabled(String catalogId);

    /** 含自身及全部子孙目录 ID（列表筛选） */
    Set<String> selfAndDescendantIds(String catalogId);

    /** 返回「父 / 子」全路径名称 */
    String fullPathName(String catalogId);

    /** 批量返回目录全路径名称 */
    java.util.Map<String, String> pathNames(java.util.Collection<String> catalogIds);
}
