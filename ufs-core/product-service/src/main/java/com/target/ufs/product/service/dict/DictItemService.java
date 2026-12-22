package com.target.ufs.product.service.dict;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.dict.DictItemSaveRequest;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.dict.AurumDictType;


public interface DictItemService {

    Page<AurumDictType> pageTypes(Integer pageNum, Integer pageSize, String typeCode, String typeName);

    Page<AurumDictItem> pageItems(Integer pageNum, Integer pageSize, String typeCode,
                                  String itemCode, String itemLabel, String enabledFlag);

    Long createItem(DictItemSaveRequest request, Long operatorId);

    void updateItem(Long id, DictItemSaveRequest request, Long operatorId);

    void deleteItem(Long id);
}