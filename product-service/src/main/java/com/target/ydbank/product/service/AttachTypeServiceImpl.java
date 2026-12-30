package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.product.convert.AttachTypeConvert;
import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeQueryDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.dto.AttachTypeVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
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

import java.util.List;
import java.util.function.Supplier;

/**
 * 产品附件类型管理实现。
 * <p>
 * 关键约束：附件编码在同一产品类型下唯一；状态流转使用条件更新（R-034）；
 * 写操作携带幂等键（R-035）。
 */
@Service
public class AttachTypeServiceImpl implements AttachTypeService {

    /** 新增附件类型幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "PRODUCT_ATTACH_TYPE_ADD";

    /** 修改附件类型幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_ATTACH_TYPE_UPDATE";

    /** 附件类型状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_ATTACH_TYPE_STATUS";

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final AttachTypeConvert attachTypeConvert;

    private final StringRedisTemplate redisTemplate;

    public AttachTypeServiceImpl(PrdAttachTypeMapper prdAttachTypeMapper, PrdTypeMapper prdTypeMapper,
                                 AttachTypeConvert attachTypeConvert, StringRedisTemplate redisTemplate) {
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.attachTypeConvert = attachTypeConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(AttachTypeAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createAttachType(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long attachTypeId, AttachTypeUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyAttachType(attachTypeId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long attachTypeId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(attachTypeId, EnableStatus.DISABLED, EnableStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long attachTypeId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(attachTypeId, EnableStatus.ENABLED, EnableStatus.DISABLED);
            return null;
        });
    }

    @Override
    public List<AttachTypeVO> list(AttachTypeQueryDTO query) {
        PrdType type = requireType(query.getProdTypeId());
        return prdAttachTypeMapper.selectList(Wrappers.<PrdAttachType>lambdaQuery()
                        .eq(PrdAttachType::getProdTypeId, type.getId())
                        .eq(StringUtils.hasText(query.getStatus()), PrdAttachType::getStatus, query.getStatus())
                        .orderByAsc(PrdAttachType::getSortNo)
                        .orderByAsc(PrdAttachType::getId))
                .stream()
                .map(attachTypeConvert::toVO)
                .toList();
    }

    @Override
    public AttachTypeVO get(Long attachTypeId) {
        return attachTypeConvert.toVO(requireAttachType(attachTypeId));
    }

    /**
     * 新增附件类型：所属产品类型必须存在，附件编码同类型内唯一。
     */
    private Long createAttachType(AttachTypeAddDTO dto) {
        PrdType type = requireType(dto.getProdTypeId());
        if (prdAttachTypeMapper.countByAttachCode(type.getId(), dto.getAttachCode()) > 0) {
            throw new BizException(ErrorCode.ATTACH_TYPE_CODE_DUPLICATED);
        }
        PrdAttachType entity = attachTypeConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setProdTypeId(type.getId());
        entity.setRequiredFlag(dto.getRequiredFlag() == null ? 0 : dto.getRequiredFlag());
        entity.setGenerableFlag(dto.getGenerableFlag() == null ? 0 : dto.getGenerableFlag());
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        entity.setStatus(EnableStatus.ENABLED.name());
        try {
            prdAttachTypeMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            // 唯一索引兜底，并发新增同一附件编码
            throw new BizException(ErrorCode.ATTACH_TYPE_CODE_DUPLICATED);
        }
        return entity.getId();
    }

    /**
     * 修改附件类型：附件编码与所属产品类型不可修改，使用 version 乐观锁。
     */
    private void modifyAttachType(Long attachTypeId, AttachTypeUpdateDTO dto) {
        PrdAttachType existing = requireAttachType(attachTypeId);
        Integer originalRequiredFlag = existing.getRequiredFlag();
        Integer originalGenerableFlag = existing.getGenerableFlag();
        Integer originalSortNo = existing.getSortNo();
        attachTypeConvert.updateEntity(dto, existing);
        // 标志位与排序号为必填列，请求未传时保持原值
        if (existing.getRequiredFlag() == null) {
            existing.setRequiredFlag(originalRequiredFlag);
        }
        if (existing.getGenerableFlag() == null) {
            existing.setGenerableFlag(originalGenerableFlag);
        }
        if (existing.getSortNo() == null) {
            existing.setSortNo(originalSortNo);
        }
        if (prdAttachTypeMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long attachTypeId, EnableStatus expected, EnableStatus target) {
        PrdAttachType existing = requireAttachType(attachTypeId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        int rows = prdAttachTypeMapper.casUpdateStatus(attachTypeId, expected.name(), target.name(),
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

    private PrdAttachType requireAttachType(Long attachTypeId) {
        PrdAttachType attachType = attachTypeId == null ? null : prdAttachTypeMapper.selectById(attachTypeId);
        if (attachType == null) {
            throw new BizException(ErrorCode.ATTACH_TYPE_NOT_FOUND);
        }
        return attachType;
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
