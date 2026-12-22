package com.target.ufs.product.service.impl.dict;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.dto.response.dict.DictItemVO;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.service.dict.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import com.target.ufs.product.common.constants.CacheNames;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DictServiceImpl implements DictService {

    private final AurumDictItemMapper dictItemMapper;

    @Override
    @Cacheable(value = CacheNames.DICT, key = "#typeCode", unless = "#result == null || #result.isEmpty()")
    public List<DictItemVO> getDictItems(String typeCode) {
        LambdaQueryWrapper<AurumDictItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AurumDictItem::getTypeCode, typeCode)
               .eq(AurumDictItem::getEnabledFlag, BoolStrEnum.TRUE.getCode())
               .orderByAsc(AurumDictItem::getSortOrder);

        List<AurumDictItem> items = dictItemMapper.selectList(wrapper);

        return items.stream().map(item -> {
            DictItemVO vo = new DictItemVO();
            vo.setCode(item.getItemCode());
            vo.setLabel(item.getItemLabel());
            vo.setValue(item.getItemValue());
            vo.setExtra(item.getItemExtra());
            return vo;
        }).collect(Collectors.toList());
    }
}