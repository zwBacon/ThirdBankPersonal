package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeQueryDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.dto.ProdTypeVO;

/**
 * 产品类型管理：新增、修改、启用与停用、查询。
 * <p>
 * 依据《产品中心》11.2、《附录 C》R-034、R-035。
 */
public interface ProdTypeService {

    /**
     * 新增产品类型：编码全局唯一，字段定义版本游标初始化为 1；
     * 存款类默认启用，理财类仅保留结构、创建即停用（第一阶段不启用）。
     *
     * @return 新产品类型 ID
     */
    Long add(ProdTypeAddDTO dto, String idempotentKey);

    /**
     * 修改产品类型：编码与产品大类创建后不可修改，使用 version 乐观锁。
     */
    void update(Long prodTypeId, ProdTypeUpdateDTO dto, String idempotentKey);

    /**
     * 启用产品类型：理财类暂不启用；状态流转使用条件更新（R-034）。
     */
    void enable(Long prodTypeId, String idempotentKey);

    /**
     * 停用产品类型：状态流转使用条件更新（R-034）。
     */
    void disable(Long prodTypeId, String idempotentKey);

    /**
     * 查询产品类型详情，含当前字段定义版本。
     */
    ProdTypeVO get(Long prodTypeId);

    /**
     * 分页查询产品类型。
     */
    Page<ProdTypeVO> page(ProdTypeQueryDTO query);
}
