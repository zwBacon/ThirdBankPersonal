package com.target.ufs.product.service.v2.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 只读字典标签解析：{@code typeCode → (itemCode → itemLabel)}。
 *
 * <p>供只读接口展示中文标签，不参与字典批量接口的 theme 逻辑。</p>
 */
@Service
@RequiredArgsConstructor
public class DictLabelResolver {

    private final AurumDictItemMapper dictItemMapper;

    @Transactional(readOnly = true)
    public Map<String, String> labels(String typeCode) {
        if (typeCode == null || typeCode.isBlank()) {
            return Map.of();
        }
        List<AurumDictItem> items = dictItemMapper.selectList(Wrappers.<AurumDictItem>lambdaQuery()
                .eq(AurumDictItem::getTypeCode, typeCode));
        Map<String, String> map = new LinkedHashMap<>();
        for (AurumDictItem item : items) {
            if (isEnabled(item) && item.getItemCode() != null) {
                map.putIfAbsent(item.getItemCode(), item.getItemLabel());
            }
        }
        return map;
    }

    private boolean isEnabled(AurumDictItem item) {
        String flag = item.getEnabledFlag();
        return BoolStrEnum.TRUE.getCode().equalsIgnoreCase(flag) || "1".equals(flag);
    }
}
