package com.target.ydbank.product.service;

import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.dto.CatalogVO;

import java.util.List;

/**
 * 产品目录服务：自关联树的维护与查询，供产品申报选择所属目录与台账筛选。
 * <p>
 * 依据《产品中心》11.2、11.3：目录编码全局唯一，编码与上级目录创建后不可修改；
 * 写操作携带幂等键（R-035），状态流转使用条件更新（R-034）。
 */
public interface CatalogService {

    /**
     * 新增目录，层级与层级路径按上级目录自动计算。
     */
    Long add(CatalogAddDTO dto, String idempotentKey);

    /**
     * 修改目录名称、排序号与备注。
     */
    void update(Long catalogId, CatalogUpdateDTO dto, String idempotentKey);

    /**
     * 启用目录。
     */
    void enable(Long catalogId, String idempotentKey);

    /**
     * 停用目录。
     */
    void disable(Long catalogId, String idempotentKey);

    /**
     * 查询目录详情。
     */
    CatalogVO get(Long catalogId);

    /**
     * 查询目录树。
     */
    List<CatalogVO> tree();
}
