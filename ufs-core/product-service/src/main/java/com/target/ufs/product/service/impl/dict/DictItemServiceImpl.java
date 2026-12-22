package com.target.ufs.product.service.impl.dict;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.dict.DictItemSaveRequest;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.dict.AurumDictType;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.mapper.dict.AurumDictTypeMapper;
import com.target.ufs.product.service.dict.DictItemService;
import com.target.ufs.product.common.constants.CacheNames;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class DictItemServiceImpl implements DictItemService {

    private final AurumDictTypeMapper dictTypeMapper;
    private final AurumDictItemMapper dictItemMapper;

    @Override
    public Page<AurumDictType> pageTypes(Integer pageNum, Integer pageSize, String typeCode, String typeName) {
        Page<AurumDictType> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumDictType> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(typeCode), AurumDictType::getTypeCode, typeCode)
                .like(StringUtils.hasText(typeName), AurumDictType::getTypeName, typeName)
                .orderByAsc(AurumDictType::getSortOrder);
        return dictTypeMapper.selectPage(page, wrapper);
    }

    @Override
    public Page<AurumDictItem> pageItems(Integer pageNum, Integer pageSize, String typeCode,
                                         String itemCode, String itemLabel, String enabledFlag) {
        Page<AurumDictItem> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumDictItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AurumDictItem::getTypeCode, typeCode)
                .like(StringUtils.hasText(itemCode), AurumDictItem::getItemCode, itemCode)
                .like(StringUtils.hasText(itemLabel), AurumDictItem::getItemLabel, itemLabel)
                .eq(StringUtils.hasText(enabledFlag), AurumDictItem::getEnabledFlag, enabledFlag)
                .orderByAsc(AurumDictItem::getSortOrder);
        return dictItemMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.DICT, allEntries = true)
    public Long createItem(DictItemSaveRequest request, Long operatorId) {
        Long count = dictItemMapper.selectCount(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, request.getTypeCode())
                .eq(AurumDictItem::getItemCode, request.getItemCode()));
        if (count != null && count > 0) {
            throw new BizException(ErrorCodeEnum.DICT_ITEM_CODE_DUPLICATE);
        }

        AurumDictItem item = new AurumDictItem();
        item.setTypeCode(request.getTypeCode());
        item.setItemCode(request.getItemCode());
        item.setItemLabel(request.getItemLabel());
        item.setItemValue(request.getItemValue());
        item.setItemExtra(request.getItemExtra());
        item.setSortOrder(request.getSortOrder());
        item.setEnabledFlag(toBoolStr(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
        item.setCreatedBy(String.valueOf(operatorId));
        item.setCreatedAt(ProductDateRangeUtils.nowStr());
        item.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        dictItemMapper.insert(item);
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.DICT, allEntries = true)
    public void updateItem(Long id, DictItemSaveRequest request, Long operatorId) {
        AurumDictItem exists = dictItemMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.DICT_ITEM_NOT_EXIST);

        Long count = dictItemMapper.selectCount(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, request.getTypeCode())
                .eq(AurumDictItem::getItemCode, request.getItemCode())
                .ne(AurumDictItem::getId, id));
        if (count != null && count > 0) {
            throw new BizException(ErrorCodeEnum.DICT_ITEM_CODE_DUPLICATE);
        }

        exists.setItemLabel(request.getItemLabel());
        exists.setItemValue(request.getItemValue());
        exists.setItemExtra(request.getItemExtra());
        exists.setSortOrder(request.getSortOrder());
        exists.setEnabledFlag(toBoolStr(request.getEnabledFlag(), BoolStrEnum.TRUE.getCode()));
        exists.setUpdatedBy(String.valueOf(operatorId));
        exists.setUpdatedAt(ProductDateRangeUtils.nowStr());
        dictItemMapper.updateById(exists);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = CacheNames.DICT, allEntries = true)
    public void deleteItem(Long id) {
        AurumDictItem exists = dictItemMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.DICT_ITEM_NOT_EXIST);
        dictItemMapper.deleteById(id);
    }

    /**
     * 入参为 null/空串时返回 {@code defaultValue}（DDL 默认 TRUE）；
     * 非空时按 Boolean.parseBoolean 解析，非 "true" 一律视为 false。
     */
    private String toBoolStr(String v, String defaultValue) {
        if (!StringUtils.hasText(v)) return defaultValue;
        return Boolean.parseBoolean(v.trim()) ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode();
    }
}
