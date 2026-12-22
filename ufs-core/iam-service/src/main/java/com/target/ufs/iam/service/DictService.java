package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.DictItemEntity;
import com.target.ufs.iam.entity.DictTypeEntity;
import com.target.ufs.iam.mapper.DictItemMapper;
import com.target.ufs.iam.mapper.DictTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 数据字典：类型统一在配置中心管理，值按 storage_type 分库。
 */
@Service
@RequiredArgsConstructor
public class DictService {

    private final DictTypeMapper dictTypeMapper;
    private final DictItemMapper dictItemMapper;

    public PageResult<DictTypeEntity> pageTypes(int pageNum, int pageSize, String appCode, String keyword) {
        Page<DictTypeEntity> page = new Page<>(pageNum, pageSize);
        dictTypeMapper.selectPage(page, Wrappers.<DictTypeEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), DictTypeEntity::getAppCode, appCode)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(DictTypeEntity::getDictTypeName, keyword)
                        .or().like(DictTypeEntity::getDictTypeCode, keyword))
                .orderByAsc(DictTypeEntity::getAppCode)
                .orderByAsc(DictTypeEntity::getId));
        return PageResult.of(page);
    }

    public List<DictTypeEntity> listTypes(String appCode) {
        return dictTypeMapper.selectList(Wrappers.<DictTypeEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), DictTypeEntity::getAppCode, appCode)
                .eq(DictTypeEntity::getStatus, "ENABLED")
                .orderByAsc(DictTypeEntity::getAppCode)
                .orderByAsc(DictTypeEntity::getId));
    }

    public DictTypeEntity createType(CfgRequests.DictTypeSaveRequest request) {
        DictTypeEntity exist = dictTypeMapper.selectOne(Wrappers.<DictTypeEntity>lambdaQuery()
                .eq(DictTypeEntity::getDictTypeCode, request.getDictTypeCode()));
        if (exist != null) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
        DictTypeEntity entity = new DictTypeEntity();
        entity.setDictTypeCode(request.getDictTypeCode());
        entity.setDictTypeName(request.getDictTypeName());
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : "CONFIG");
        entity.setStorageType(StringUtils.hasText(request.getStorageType()) ? request.getStorageType() : "LOCAL");
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "ENABLED");
        entity.setRemark(request.getRemark());
        dictTypeMapper.insert(entity);
        return entity;
    }

    public DictTypeEntity updateType(Long id, CfgRequests.DictTypeSaveRequest request) {
        DictTypeEntity entity = requireType(id);
        DictTypeEntity sameCode = dictTypeMapper.selectOne(Wrappers.<DictTypeEntity>lambdaQuery()
                .eq(DictTypeEntity::getDictTypeCode, request.getDictTypeCode()));
        if (sameCode != null && !Objects.equals(sameCode.getId(), id)) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
        entity.setDictTypeCode(request.getDictTypeCode());
        entity.setDictTypeName(request.getDictTypeName());
        entity.setAppCode(request.getAppCode());
        entity.setStorageType(request.getStorageType());
        entity.setStatus(request.getStatus());
        entity.setRemark(request.getRemark());
        dictTypeMapper.updateById(entity);
        return entity;
    }

    public void deleteType(Long id) {
        DictTypeEntity entity = requireType(id);
        if ("LOCAL".equals(entity.getStorageType())) {
            dictItemMapper.delete(Wrappers.<DictItemEntity>lambdaQuery()
                    .eq(DictItemEntity::getDictTypeCode, entity.getDictTypeCode()));
        }
        dictTypeMapper.deleteById(id);
    }

    public List<DictItemEntity> listItems(String typeCode) {
        requireLocal(typeCode);
        return dictItemMapper.selectList(Wrappers.<DictItemEntity>lambdaQuery()
                .eq(DictItemEntity::getDictTypeCode, typeCode)
                .orderByAsc(DictItemEntity::getSortNo)
                .orderByAsc(DictItemEntity::getId));
    }

    public DictItemEntity createItem(String typeCode, CfgRequests.DictItemSaveRequest request) {
        requireLocal(typeCode);
        DictItemEntity exist = dictItemMapper.selectOne(Wrappers.<DictItemEntity>lambdaQuery()
                .eq(DictItemEntity::getDictTypeCode, typeCode)
                .eq(DictItemEntity::getItemCode, request.getItemCode()));
        if (exist != null) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
        DictItemEntity entity = new DictItemEntity();
        entity.setDictTypeCode(typeCode);
        entity.setItemCode(request.getItemCode());
        entity.setItemLabel(request.getItemLabel());
        entity.setItemValue(StringUtils.hasText(request.getItemValue())
                ? request.getItemValue() : request.getItemCode());
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "ENABLED");
        entity.setRemark(request.getRemark());
        dictItemMapper.insert(entity);
        return entity;
    }

    public DictItemEntity updateItem(Long id, CfgRequests.DictItemSaveRequest request) {
        DictItemEntity entity = dictItemMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        requireLocal(entity.getDictTypeCode());
        entity.setItemCode(request.getItemCode());
        entity.setItemLabel(request.getItemLabel());
        entity.setItemValue(request.getItemValue());
        entity.setSortNo(request.getSortNo());
        entity.setStatus(request.getStatus());
        entity.setRemark(request.getRemark());
        dictItemMapper.updateById(entity);
        return entity;
    }

    public void deleteItem(Long id) {
        DictItemEntity entity = dictItemMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        requireLocal(entity.getDictTypeCode());
        dictItemMapper.deleteById(id);
    }

    private DictTypeEntity requireType(Long id) {
        DictTypeEntity entity = dictTypeMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        return entity;
    }

    /** REMOTE 类型字典值在业务库，配置中心只读类型。 */
    private void requireLocal(String typeCode) {
        DictTypeEntity type = dictTypeMapper.selectOne(Wrappers.<DictTypeEntity>lambdaQuery()
                .eq(DictTypeEntity::getDictTypeCode, typeCode));
        if (type == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        if (!"LOCAL".equals(type.getStorageType())) {
            throw new BizException(CfgErrorCode.NOT_SUPPORTED);
        }
    }
}
