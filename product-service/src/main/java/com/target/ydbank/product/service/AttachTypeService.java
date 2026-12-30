package com.target.ydbank.product.service;

import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeQueryDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.dto.AttachTypeVO;

import java.util.List;

/**
 * 产品附件类型管理：按产品类型配置附件清单。
 * <p>
 * 依据《产品中心》11.2：附件配置附件编码、名称、是否必需、是否可生成、排序。
 */
public interface AttachTypeService {

    /**
     * 新增附件类型：附件编码在同一产品类型下唯一。
     *
     * @return 新附件类型 ID
     */
    Long add(AttachTypeAddDTO dto, String idempotentKey);

    /**
     * 修改附件类型：附件编码与所属产品类型创建后不可修改。
     */
    void update(Long attachTypeId, AttachTypeUpdateDTO dto, String idempotentKey);

    /**
     * 启用附件类型：状态流转使用条件更新（R-034）。
     */
    void enable(Long attachTypeId, String idempotentKey);

    /**
     * 停用附件类型：状态流转使用条件更新（R-034）。
     */
    void disable(Long attachTypeId, String idempotentKey);

    /**
     * 查询指定产品类型的附件清单，按排序号升序。
     */
    List<AttachTypeVO> list(AttachTypeQueryDTO query);

    /**
     * 查询附件类型详情。
     */
    AttachTypeVO get(Long attachTypeId);
}
