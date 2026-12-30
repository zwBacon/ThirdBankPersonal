package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.convert.ProdTypeConvert;
import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeQueryDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.dto.ProdTypeVO;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.ProductCategory;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;

/**
 * 产品类型管理实现。
 * <p>
 * 关键约束：产品类型编码全局唯一；状态流转使用条件更新（R-034）；写操作携带幂等键（R-035）；
 * 理财类产品类型保留结构、第一阶段不启用（《产品中心》11.2）。
 */
@Service
public class ProdTypeServiceImpl implements ProdTypeService {

    /** 新增产品类型幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "PRODUCT_TYPE_ADD";

    /** 修改产品类型幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_TYPE_UPDATE";

    /** 产品类型状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_TYPE_STATUS";

    private final PrdTypeMapper prdTypeMapper;

    private final ProdTypeConvert prodTypeConvert;

    private final StringRedisTemplate redisTemplate;

    public ProdTypeServiceImpl(PrdTypeMapper prdTypeMapper, ProdTypeConvert prodTypeConvert,
                               StringRedisTemplate redisTemplate) {
        this.prdTypeMapper = prdTypeMapper;
        this.prodTypeConvert = prodTypeConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(ProdTypeAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createType(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long prodTypeId, ProdTypeUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyType(prodTypeId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long prodTypeId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(prodTypeId, EnableStatus.DISABLED, EnableStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long prodTypeId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(prodTypeId, EnableStatus.ENABLED, EnableStatus.DISABLED);
            return null;
        });
    }

    @Override
    public ProdTypeVO get(Long prodTypeId) {
        return prodTypeConvert.toVO(requireType(prodTypeId));
    }

    @Override
    public Page<ProdTypeVO> page(ProdTypeQueryDTO query) {
        Page<PrdType> page = prdTypeMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<PrdType>lambdaQuery()
                        .and(StringUtils.hasText(query.getKeyword()), wrapper -> wrapper
                                .like(PrdType::getProdTypeCode, query.getKeyword())
                                .or()
                                .like(PrdType::getProdTypeName, query.getKeyword()))
                        .eq(StringUtils.hasText(query.getCategory()), PrdType::getCategory, query.getCategory())
                        .eq(StringUtils.hasText(query.getStatus()), PrdType::getStatus, query.getStatus())
                        .orderByAsc(PrdType::getSortNo)
                        .orderByAsc(PrdType::getId));
        Page<ProdTypeVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(prodTypeConvert::toVO).toList());
        return result;
    }

    /**
     * 新增产品类型：编码全局唯一且停用后不可复用，字段定义版本游标从 1 开始。
     */
    private Long createType(ProdTypeAddDTO dto) {
        ProductCategory category = ProductCategory.parse(dto.getCategory());
        if (category == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "产品大类只能为 DEPOSIT 或 FINANCE");
        }
        if (prdTypeMapper.countByTypeCode(dto.getProdTypeCode()) > 0) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_CODE_DUPLICATED);
        }
        PrdType entity = prodTypeConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setCategory(category.name());
        entity.setFieldVersion(1);
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        // 第一阶段仅启用存款类；理财类保留字段定义与附件配置结构，暂不启用
        entity.setStatus(category == ProductCategory.FINANCE
                ? EnableStatus.DISABLED.name() : EnableStatus.ENABLED.name());
        try {
            prdTypeMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            // 唯一索引兜底，并发新增同一编码
            throw new BizException(ErrorCode.PRODUCT_TYPE_CODE_DUPLICATED);
        }
        return entity.getId();
    }

    /**
     * 修改产品类型：编码与产品大类创建后不可修改，字段定义版本游标不随修改变化。
     */
    private void modifyType(Long prodTypeId, ProdTypeUpdateDTO dto) {
        PrdType existing = requireType(prodTypeId);
        Integer originalSortNo = existing.getSortNo();
        prodTypeConvert.updateEntity(dto, existing);
        if (existing.getSortNo() == null) {
            // 排序号为必填列，请求未传时保持原值
            existing.setSortNo(originalSortNo);
        }
        if (prdTypeMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long prodTypeId, EnableStatus expected, EnableStatus target) {
        PrdType existing = requireType(prodTypeId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (target == EnableStatus.ENABLED && ProductCategory.FINANCE.name().equals(existing.getCategory())) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_FINANCE_DISABLED);
        }
        int rows = prdTypeMapper.casUpdateStatus(prodTypeId, expected.name(), target.name(),
                UserContextHolder.get());
        if (rows == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    private PrdType requireType(Long prodTypeId) {
        PrdType type = prodTypeId == null ? null : prdTypeMapper.selectById(prodTypeId);
        if (type == null) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_NOT_FOUND);
        }
        return type;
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
