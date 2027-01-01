package com.target.ydbank.config.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.platform.dto.DictItemAddDTO;
import com.target.ydbank.config.platform.dto.DictItemUpdateDTO;
import com.target.ydbank.config.platform.dto.DictItemVO;
import com.target.ydbank.config.platform.dto.DictTypeAddDTO;
import com.target.ydbank.config.platform.dto.DictTypeQueryDTO;
import com.target.ydbank.config.platform.dto.DictTypeUpdateDTO;
import com.target.ydbank.config.platform.dto.DictTypeVO;
import com.target.ydbank.config.platform.entity.PltDictItem;
import com.target.ydbank.config.platform.entity.PltDictType;
import com.target.ydbank.config.platform.mapper.PltDictItemMapper;
import com.target.ydbank.config.platform.mapper.PltDictTypeMapper;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 字典管理实现。
 * <p>
 * 模块隔离由数据范围拦截器自动追加 module_code 条件（R-021）；全局字典跨模块只读，
 * 需要读取其他模块的全局字典时使用显式旁路，禁止依赖缺失 module_code 放行。
 */
@Service
@Slf4j
public class PlatformDictServiceImpl implements PlatformDictService {

    /** 新增字典类型幂等业务类型 */
    private static final String BIZ_TYPE_ADD_TYPE = "PLATFORM_DICT_TYPE_ADD";

    /** 修改字典类型幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE_TYPE = "PLATFORM_DICT_TYPE_UPDATE";

    /** 新增字典项幂等业务类型 */
    private static final String BIZ_TYPE_ADD_ITEM = "PLATFORM_DICT_ITEM_ADD";

    /** 修改字典项幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE_ITEM = "PLATFORM_DICT_ITEM_UPDATE";

    /** 字典项启停幂等业务类型 */
    private static final String BIZ_TYPE_ITEM_ENABLED = "PLATFORM_DICT_ITEM_ENABLED";

    /** 新增场景的排他 ID 占位值 */
    private static final Long NO_EXCLUDE_ID = 0L;

    /** 全局字典维护模块：配置中心平台 */
    private static final String PLATFORM_MODULE = "CONFIG";

    /** 启用 */
    private static final int ENABLED = 1;

    private final PltDictTypeMapper dictTypeMapper;

    private final PltDictItemMapper dictItemMapper;

    private final StringRedisTemplate redisTemplate;

    public PlatformDictServiceImpl(PltDictTypeMapper dictTypeMapper, PltDictItemMapper dictItemMapper,
                                   StringRedisTemplate redisTemplate) {
        this.dictTypeMapper = dictTypeMapper;
        this.dictItemMapper = dictItemMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<DictTypeVO> listTypes(DictTypeQueryDTO query) {
        String module = ModuleScope.resolve(query.getModuleCode());
        String current = ModuleScope.current();
        List<PltDictType> types = ModuleScope.inModule(module, () -> dictTypeMapper.selectList(
                Wrappers.<PltDictType>lambdaQuery()
                        .like(StringUtils.hasText(query.getDictTypeCode()), PltDictType::getDictTypeCode,
                                query.getDictTypeCode())
                        .like(StringUtils.hasText(query.getDictTypeName()), PltDictType::getDictTypeName,
                                query.getDictTypeName())
                        .eq(StringUtils.hasText(query.getStatus()), PltDictType::getStatus, query.getStatus())
                        .orderByAsc(PltDictType::getDictTypeCode)));
        Map<Long, PltDictType> merged = new LinkedHashMap<>();
        types.forEach(type -> merged.put(type.getId(), type));
        // 全局字典由平台维护，业务模块只读引用，跨模块读取需显式旁路
        DataScopeInterceptor.callBypassed(dictTypeMapper::selectGlobalTypes).stream()
                .filter(type -> matches(type, query))
                .forEach(type -> merged.putIfAbsent(type.getId(), type));
        List<DictTypeVO> result = new ArrayList<>(merged.size());
        for (PltDictType type : merged.values()) {
            result.add(toTypeVO(type, current));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addType(DictTypeAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD_TYPE, idempotentKey, () -> {
            String module = ModuleScope.current();
            if (dictTypeMapper.countByCode(module, dto.getDictTypeCode(), NO_EXCLUDE_ID) > 0) {
                throw new BizException(ErrorCode.DICT_TYPE_DUPLICATED);
            }
            PltDictType entity = new PltDictType();
            entity.setModuleCode(module);
            entity.setDictTypeCode(dto.getDictTypeCode());
            entity.setDictTypeName(dto.getDictTypeName());
            entity.setGlobalFlag(0);
            entity.setStatus("ENABLED");
            entity.setRemark(dto.getRemark());
            try {
                dictTypeMapper.insert(entity);
            } catch (DuplicateKeyException ex) {
                throw new BizException(ErrorCode.DICT_TYPE_DUPLICATED);
            }
            return entity.getId();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateType(Long typeId, DictTypeUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE_TYPE, idempotentKey, () -> {
            PltDictType existing = requireType(typeId, true);
            existing.setDictTypeName(dto.getDictTypeName());
            existing.setRemark(dto.getRemark());
            if (dictTypeMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    public List<DictItemVO> listItems(String dictTypeCode, String moduleCode) {
        String module = ModuleScope.resolve(moduleCode);
        PltDictType type = ModuleScope.inModule(module, () -> findTypeByCode(dictTypeCode));
        if (type == null) {
            type = findTypeByCodeAcrossModules(dictTypeCode);
        }
        if (type == null) {
            throw new BizException(ErrorCode.DICT_NOT_FOUND);
        }
        Long typeId = type.getId();
        String typeModule = type.getModuleCode();
        Supplier<List<PltDictItem>> query = () -> dictItemMapper.selectList(
                Wrappers.<PltDictItem>lambdaQuery()
                        .eq(PltDictItem::getDictTypeId, typeId)
                        .eq(PltDictItem::getModuleCode, typeModule)
                        .orderByAsc(PltDictItem::getSortNo)
                        .orderByAsc(PltDictItem::getId));
        List<PltDictItem> items = Objects.equals(typeModule, ModuleScope.current())
                ? query.get() : DataScopeInterceptor.callBypassed(query::get);
        return items.stream().map(this::toItemVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addItem(DictItemAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD_ITEM, idempotentKey, () -> {
            PltDictType type = requireType(dto.getDictTypeId(), true);
            if (dictItemMapper.countByItemCode(type.getId(), dto.getItemCode(), NO_EXCLUDE_ID) > 0) {
                throw new BizException(ErrorCode.DICT_ITEM_DUPLICATED);
            }
            PltDictItem entity = new PltDictItem();
            entity.setModuleCode(type.getModuleCode());
            entity.setDictTypeId(type.getId());
            entity.setItemCode(dto.getItemCode());
            entity.setItemValue(dto.getItemValue());
            entity.setItemLabel(dto.getItemLabel());
            entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
            entity.setEnabledFlag(ENABLED);
            entity.setRemark(dto.getRemark());
            try {
                dictItemMapper.insert(entity);
            } catch (DuplicateKeyException ex) {
                throw new BizException(ErrorCode.DICT_ITEM_DUPLICATED);
            }
            return entity.getId();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateItem(Long itemId, DictItemUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE_ITEM, idempotentKey, () -> {
            PltDictItem existing = requireItem(itemId);
            // R-020：value 创建后不可修改，此处只改显示名、排序与备注
            existing.setItemLabel(dto.getItemLabel());
            existing.setSortNo(dto.getSortNo() == null ? existing.getSortNo() : dto.getSortNo());
            existing.setRemark(dto.getRemark());
            if (dictItemMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeItemEnabled(Long itemId, Integer enabledFlag, String idempotentKey) {
        withIdempotent(BIZ_TYPE_ITEM_ENABLED, idempotentKey, () -> {
            if (enabledFlag == null || (enabledFlag != 0 && enabledFlag != ENABLED)) {
                throw new BizException(ErrorCode.PARAM_INVALID);
            }
            PltDictItem existing = requireItem(itemId);
            if (Objects.equals(existing.getEnabledFlag(), enabledFlag)) {
                return null;
            }
            if (dictItemMapper.casUpdateEnabled(itemId, existing.getEnabledFlag(), enabledFlag,
                    UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    /**
     * 获取字典类型：跨模块读取需显式旁路，写入要求本模块且非其他模块维护的全局字典。
     */
    private PltDictType requireType(Long typeId, boolean write) {
        PltDictType type = DataScopeInterceptor.callBypassed(() -> dictTypeMapper.selectById(typeId));
        if (type == null) {
            throw new BizException(ErrorCode.DICT_NOT_FOUND);
        }
        String current = ModuleScope.current();
        if (!write) {
            return type;
        }
        if (!Objects.equals(type.getModuleCode(), current)) {
            if (type.getGlobalFlag() != null && type.getGlobalFlag() == ENABLED
                    && !PLATFORM_MODULE.equals(current)) {
                throw new BizException(ErrorCode.DICT_GLOBAL_READONLY);
            }
            throw new BizException(ErrorCode.MODULE_ACCESS_DENIED);
        }
        return type;
    }

    /**
     * 获取字典项：跨模块读取需显式旁路，写入要求所属字典类型在本模块。
     */
    private PltDictItem requireItem(Long itemId) {
        PltDictItem item = DataScopeInterceptor.callBypassed(() -> dictItemMapper.selectById(itemId));
        if (item == null) {
            throw new BizException(ErrorCode.DICT_NOT_FOUND);
        }
        requireType(item.getDictTypeId(), true);
        if (!Objects.equals(item.getModuleCode(), ModuleScope.current())) {
            throw new BizException(ErrorCode.MODULE_ACCESS_DENIED);
        }
        return item;
    }

    private PltDictType findTypeByCode(String dictTypeCode) {
        if (!StringUtils.hasText(dictTypeCode)) {
            log.info("findTypeByCode dictTypeCode is empty:{}",dictTypeCode);
            throw new BizException(ErrorCode.PARAM_MISSING);
        }
        return dictTypeMapper.selectOne(Wrappers.<PltDictType>lambdaQuery()
                .eq(PltDictType::getDictTypeCode, dictTypeCode));
    }

    private PltDictType findTypeByCodeAcrossModules(String dictTypeCode) {
        return DataScopeInterceptor.callBypassed(() -> dictTypeMapper.selectOne(
                Wrappers.<PltDictType>lambdaQuery()
                        .eq(PltDictType::getDictTypeCode, dictTypeCode)
                        .eq(PltDictType::getGlobalFlag, ENABLED)
                        .orderByAsc(PltDictType::getModuleCode)
                        .last("LIMIT 1")));
    }

    private boolean matches(PltDictType type, DictTypeQueryDTO query) {
        if (StringUtils.hasText(query.getDictTypeCode())
                && !type.getDictTypeCode().contains(query.getDictTypeCode())) {
            return false;
        }
        if (StringUtils.hasText(query.getDictTypeName())
                && !type.getDictTypeName().contains(query.getDictTypeName())) {
            return false;
        }
        return !StringUtils.hasText(query.getStatus()) || query.getStatus().equals(type.getStatus());
    }

    private DictTypeVO toTypeVO(PltDictType type, String currentModule) {
        DictTypeVO vo = new DictTypeVO();
        vo.setId(type.getId());
        vo.setModuleCode(type.getModuleCode());
        vo.setDictTypeCode(type.getDictTypeCode());
        vo.setDictTypeName(type.getDictTypeName());
        vo.setGlobalFlag(type.getGlobalFlag());
        vo.setStatus(type.getStatus());
        vo.setRemark(type.getRemark());
        boolean global = type.getGlobalFlag() != null && type.getGlobalFlag() == ENABLED;
        vo.setReadonly(global && !Objects.equals(type.getModuleCode(), currentModule));
        return vo;
    }

    private DictItemVO toItemVO(PltDictItem item) {
        DictItemVO vo = new DictItemVO();
        vo.setId(item.getId());
        vo.setModuleCode(item.getModuleCode());
        vo.setDictTypeId(item.getDictTypeId());
        vo.setItemCode(item.getItemCode());
        vo.setItemValue(item.getItemValue());
        vo.setItemLabel(item.getItemLabel());
        vo.setSortNo(item.getSortNo());
        vo.setEnabledFlag(item.getEnabledFlag());
        vo.setRemark(item.getRemark());
        return vo;
    }

    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
