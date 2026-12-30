package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.product.convert.CatalogConvert;
import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.dto.CatalogVO;
import com.target.ydbank.product.entity.PrdCatalog;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.mapper.PrdCatalogMapper;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 产品目录实现。
 * <p>
 * 目录为自关联树：层级与层级路径由上级目录推导，编码全局唯一且创建后不可修改，
 * 上级目录创建后不可调整（避免已归类产品脱离目录树）。
 */
@Service
public class CatalogServiceImpl implements CatalogService {

    /** 新增目录幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "PRODUCT_CATALOG_ADD";

    /** 修改目录幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_CATALOG_UPDATE";

    /** 目录状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_CATALOG_STATUS";

    /** 目录路径分隔符 */
    private static final String PATH_SEPARATOR = "/";

    private final PrdCatalogMapper prdCatalogMapper;

    private final CatalogConvert catalogConvert;

    private final StringRedisTemplate redisTemplate;

    public CatalogServiceImpl(PrdCatalogMapper prdCatalogMapper, CatalogConvert catalogConvert,
                              StringRedisTemplate redisTemplate) {
        this.prdCatalogMapper = prdCatalogMapper;
        this.catalogConvert = catalogConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(CatalogAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createCatalog(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long catalogId, CatalogUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyCatalog(catalogId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long catalogId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(catalogId, EnableStatus.DISABLED, EnableStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long catalogId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(catalogId, EnableStatus.ENABLED, EnableStatus.DISABLED);
            return null;
        });
    }

    @Override
    public CatalogVO get(Long catalogId) {
        return catalogConvert.toVO(requireCatalog(catalogId));
    }

    @Override
    public List<CatalogVO> tree() {
        List<PrdCatalog> catalogs = prdCatalogMapper.selectList(Wrappers.<PrdCatalog>lambdaQuery()
                .orderByAsc(PrdCatalog::getSortNo)
                .orderByAsc(PrdCatalog::getId));
        Map<Long, CatalogVO> index = new LinkedHashMap<>();
        for (PrdCatalog catalog : catalogs) {
            CatalogVO vo = catalogConvert.toVO(catalog);
            vo.setChildren(new ArrayList<>());
            index.put(catalog.getId(), vo);
        }
        List<CatalogVO> roots = new ArrayList<>();
        for (PrdCatalog catalog : catalogs) {
            CatalogVO vo = index.get(catalog.getId());
            CatalogVO parent = catalog.getParentId() == null ? null : index.get(catalog.getParentId());
            if (parent == null) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    /**
     * 新增目录：编码唯一、上级目录存在，层级与层级路径按上级推导。
     */
    private Long createCatalog(CatalogAddDTO dto) {
        if (prdCatalogMapper.countByCatalogCode(dto.getCatalogCode()) > 0) {
            throw new BizException(ErrorCode.PRODUCT_CATALOG_CODE_DUPLICATED);
        }
        PrdCatalog entity = catalogConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setStatus(EnableStatus.ENABLED.name());
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        if (dto.getParentId() == null) {
            entity.setCatalogLevel(1);
            entity.setCatalogPath(PATH_SEPARATOR + entity.getId());
        } else {
            PrdCatalog parent = requireCatalog(dto.getParentId());
            entity.setCatalogLevel(parent.getCatalogLevel() + 1);
            entity.setCatalogPath(parent.getCatalogPath() + PATH_SEPARATOR + entity.getId());
        }
        try {
            prdCatalogMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.PRODUCT_CATALOG_CODE_DUPLICATED);
        }
        return entity.getId();
    }

    /**
     * 修改目录：编码与上级目录不可改，排序号为必填列，请求未传时保持原值。
     */
    private void modifyCatalog(Long catalogId, CatalogUpdateDTO dto) {
        PrdCatalog existing = requireCatalog(catalogId);
        Integer originalSortNo = existing.getSortNo();
        catalogConvert.updateEntity(dto, existing);
        if (existing.getSortNo() == null) {
            existing.setSortNo(originalSortNo);
        }
        if (prdCatalogMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long catalogId, EnableStatus expected, EnableStatus target) {
        PrdCatalog existing = requireCatalog(catalogId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (prdCatalogMapper.casUpdateStatus(catalogId, expected.name(), target.name(),
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    private PrdCatalog requireCatalog(Long catalogId) {
        PrdCatalog catalog = catalogId == null ? null : prdCatalogMapper.selectById(catalogId);
        if (catalog == null) {
            throw new BizException(ErrorCode.PRODUCT_CATALOG_NOT_FOUND);
        }
        return catalog;
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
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
