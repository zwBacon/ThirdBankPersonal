package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.DictItemAddDTO;
import com.target.ydbank.config.platform.dto.DictItemUpdateDTO;
import com.target.ydbank.config.platform.dto.DictItemVO;
import com.target.ydbank.config.platform.dto.DictTypeAddDTO;
import com.target.ydbank.config.platform.dto.DictTypeQueryDTO;
import com.target.ydbank.config.platform.dto.DictTypeUpdateDTO;
import com.target.ydbank.config.platform.dto.DictTypeVO;

import java.util.List;

/**
 * 字典管理：字典类型与字典项维护。
 * <p>
 * 依据《平台能力》R-020、R-021：字典值创建后不可修改、字典项不可删除仅可停用；
 * 全局字典由平台维护、业务模块只读；模块字典仅本模块可见可改。
 */
public interface PlatformDictService {

    /**
     * 查询字典类型：本模块字典 + 全局字典（标记只读）。
     */
    List<DictTypeVO> listTypes(DictTypeQueryDTO query);

    /**
     * 新增模块字典类型，归属模块取当前模块上下文。
     */
    Long addType(DictTypeAddDTO dto, String idempotentKey);

    /**
     * 修改字典类型名称与备注描述。
     */
    void updateType(Long typeId, DictTypeUpdateDTO dto, String idempotentKey);

    /**
     * 按字典类型编码查询字典项，全局字典跨模块只读可见。
     */
    List<DictItemVO> listItems(String dictTypeCode, String moduleCode);

    /**
     * 新增字典项，字典值创建后不可修改。
     */
    Long addItem(DictItemAddDTO dto, String idempotentKey);

    /**
     * 修改字典项显示名、排序与备注，字典值不可修改。
     */
    void updateItem(Long itemId, DictItemUpdateDTO dto, String idempotentKey);

    /**
     * 启用或停用字典项；字典项不可删除。
     */
    void changeItemEnabled(Long itemId, Integer enabledFlag, String idempotentKey);
}
