package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.product.convert.FieldDefConvert;
import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefQueryDTO;
import com.target.ydbank.product.dto.FieldDefSnapshotVO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVO;
import com.target.ydbank.product.dto.FieldDefVersionVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldDataType;
import com.target.ydbank.product.enums.FieldStage;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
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
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 产品字段定义管理实现。
 * <p>
 * 版本模型：同一产品类型的每一版字段定义整体留存、不可修改。任何变更均以
 * 「复制当前版本全部字段 + 应用变更」生成新版本，并条件递增 {@code prd_type.field_version}
 * （R-024、R-034）。产品创建时固化版本号与字段清单，后续变更不影响已创建产品。
 */
@Service
public class FieldDefServiceImpl implements FieldDefService {

    /** 新增字段定义幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "PRODUCT_FIELD_ADD";

    /** 修改字段定义幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_FIELD_UPDATE";

    /** 字段定义状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_FIELD_STATUS";

    private final PrdFieldDefMapper prdFieldDefMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final FieldDefConvert fieldDefConvert;

    private final StringRedisTemplate redisTemplate;

    public FieldDefServiceImpl(PrdFieldDefMapper prdFieldDefMapper, PrdTypeMapper prdTypeMapper,
                               FieldDefConvert fieldDefConvert, StringRedisTemplate redisTemplate) {
        this.prdFieldDefMapper = prdFieldDefMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.fieldDefConvert = fieldDefConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FieldDefAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createFieldDef(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long fieldId, FieldDefUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyFieldDef(fieldId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long fieldId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(fieldId, EnableStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long fieldId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(fieldId, EnableStatus.DISABLED);
            return null;
        });
    }

    @Override
    public List<FieldDefVO> list(FieldDefQueryDTO query) {
        PrdType type = requireType(query.getProdTypeId());
        int defVersion = query.getDefVersion() == null ? type.getFieldVersion() : query.getDefVersion();
        return prdFieldDefMapper.selectList(Wrappers.<PrdFieldDef>lambdaQuery()
                        .eq(PrdFieldDef::getProdTypeId, type.getId())
                        .eq(PrdFieldDef::getDefVersion, defVersion)
                        .eq(StringUtils.hasText(query.getStage()), PrdFieldDef::getStage, query.getStage())
                        .eq(StringUtils.hasText(query.getStatus()), PrdFieldDef::getStatus, query.getStatus())
                        .orderByAsc(PrdFieldDef::getSortNo)
                        .orderByAsc(PrdFieldDef::getId))
                .stream()
                .map(fieldDefConvert::toVO)
                .toList();
    }

    @Override
    public List<FieldDefVersionVO> versions(Long prodTypeId) {
        PrdType type = requireType(prodTypeId);
        List<FieldDefVersionVO> stats = prdFieldDefMapper.selectVersionStats(prodTypeId);
        for (FieldDefVersionVO item : stats) {
            item.setCurrent(Objects.equals(item.getDefVersion(), type.getFieldVersion()));
        }
        return stats;
    }

    @Override
    public FieldDefSnapshotVO snapshot(Long prodTypeId) {
        PrdType type = requireType(prodTypeId);
        Integer fieldVersion = type.getFieldVersion();
        FieldDefSnapshotVO snapshot = new FieldDefSnapshotVO();
        snapshot.setProdTypeId(type.getId());
        snapshot.setProdTypeCode(type.getProdTypeCode());
        snapshot.setFieldVersion(fieldVersion);
        snapshot.setFields(prdFieldDefMapper.selectByTypeAndVersion(type.getId(), fieldVersion).stream()
                .map(fieldDefConvert::toVO)
                .toList());
        return snapshot;
    }

    /**
     * 新增字段定义：在当前版本基础上生成新版本，字段编码在当前版本内唯一。
     */
    private Long createFieldDef(FieldDefAddDTO dto) {
        PrdType type = requireType(dto.getProdTypeId());
        validateFieldAttributes(dto.getDataType(), dto.getStage(), dto.getDictTypeCode());
        Integer currentVersion = type.getFieldVersion();
        if (prdFieldDefMapper.countByFieldCode(type.getId(), currentVersion, dto.getFieldCode()) > 0) {
            throw new BizException(ErrorCode.FIELD_DEF_CODE_DUPLICATED);
        }
        PrdFieldDef target = fieldDefConvert.toEntity(dto);
        target.setId(IdWorker.getId());
        target.setProdTypeId(type.getId());
        target.setRequiredFlag(dto.getRequiredFlag() == null ? 0 : dto.getRequiredFlag());
        target.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        target.setStatus(EnableStatus.ENABLED.name());
        publishNewVersion(type, target, null);
        return target.getId();
    }

    /**
     * 修改字段定义：仅当前版本可改，其余版本只读；变更以新版本发布。
     */
    private void modifyFieldDef(Long fieldId, FieldDefUpdateDTO dto) {
        PrdFieldDef existing = requireFieldDef(fieldId);
        PrdType type = requireCurrentVersion(existing);
        validateFieldAttributes(dto.getDataType(), dto.getStage(), dto.getDictTypeCode());
        PrdFieldDef target = copyForNewVersion(existing, type.getFieldVersion() + 1);
        Integer originalRequiredFlag = target.getRequiredFlag();
        Integer originalSortNo = target.getSortNo();
        fieldDefConvert.updateEntity(dto, target);
        if (target.getRequiredFlag() == null) {
            // 必填标志为必填列，请求未传时保持原值
            target.setRequiredFlag(originalRequiredFlag);
        }
        if (target.getSortNo() == null) {
            target.setSortNo(originalSortNo);
        }
        publishNewVersion(type, target, existing.getId());
    }

    /**
     * 启停字段定义：历史版本只读，变更以新版本发布。
     */
    private void changeStatus(Long fieldId, EnableStatus targetStatus) {
        PrdFieldDef existing = requireFieldDef(fieldId);
        PrdType type = requireCurrentVersion(existing);
        if (targetStatus.name().equals(existing.getStatus())) {
            return;
        }
        PrdFieldDef target = copyForNewVersion(existing, type.getFieldVersion() + 1);
        target.setStatus(targetStatus.name());
        publishNewVersion(type, target, existing.getId());
    }

    /**
     * 发布新版本：复制当前版本全部字段、写入变更后字段、条件递增版本游标（R-024、R-034）。
     *
     * @param type            产品类型，其 {@code fieldVersion} 为当前版本
     * @param changed         变更后的字段定义，版本号写为新版本
     * @param replacedFieldId 被替换的当前版本字段 ID，新增字段时为 null
     */
    private void publishNewVersion(PrdType type, PrdFieldDef changed, Long replacedFieldId) {
        int currentVersion = type.getFieldVersion();
        int newVersion = currentVersion + 1;
        changed.setDefVersion(newVersion);
        for (PrdFieldDef def : prdFieldDefMapper.selectByTypeAndVersion(type.getId(), currentVersion)) {
            if (replacedFieldId != null && replacedFieldId.equals(def.getId())) {
                continue;
            }
            try {
                prdFieldDefMapper.insert(copyForNewVersion(def, newVersion));
            } catch (DuplicateKeyException ex) {
                throw new BizException(ErrorCode.FIELD_DEF_CODE_DUPLICATED);
            }
        }
        try {
            prdFieldDefMapper.insert(changed);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.FIELD_DEF_CODE_DUPLICATED);
        }
        if (prdTypeMapper.casUpdateFieldVersion(type.getId(), currentVersion, newVersion,
                UserContextHolder.get()) == 0) {
            // 版本游标已被其他请求推进，事务回滚本次新版本
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 复制字段定义为新版本：主键重新生成，版本号替换，其余属性原样保留。
     */
    private PrdFieldDef copyForNewVersion(PrdFieldDef source, int newVersion) {
        PrdFieldDef copy = new PrdFieldDef();
        copy.setId(IdWorker.getId());
        copy.setProdTypeId(source.getProdTypeId());
        copy.setDefVersion(newVersion);
        copy.setFieldCode(source.getFieldCode());
        copy.setFieldName(source.getFieldName());
        copy.setDataType(source.getDataType());
        copy.setStage(source.getStage());
        copy.setGroupName(source.getGroupName());
        copy.setRequiredFlag(source.getRequiredFlag());
        copy.setValidateRule(source.getValidateRule());
        copy.setDictTypeCode(source.getDictTypeCode());
        copy.setLinkRule(source.getLinkRule());
        copy.setSortNo(source.getSortNo());
        copy.setStatus(source.getStatus());
        copy.setRemark(source.getRemark());
        return copy;
    }

    /**
     * 字段属性校验：数据类型与阶段取值合法，字典类型必须指定字典来源。
     */
    private void validateFieldAttributes(String dataType, String stage, String dictTypeCode) {
        FieldDataType type = FieldDataType.parse(dataType);
        if (type == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数据类型不合法");
        }
        if (FieldStage.parse(stage) == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "所属阶段只能为 DECLARE 或 ISSUE");
        }
        if (type == FieldDataType.DICT && !StringUtils.hasText(dictTypeCode)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数据类型为 DICT 时必须指定字典来源编码");
        }
    }

    /**
     * 校验字段定义属于当前版本，历史版本只读（R-024）。
     */
    private PrdType requireCurrentVersion(PrdFieldDef fieldDef) {
        PrdType type = requireType(fieldDef.getProdTypeId());
        if (!Objects.equals(fieldDef.getDefVersion(), type.getFieldVersion())) {
            throw new BizException(ErrorCode.FIELD_DEF_VERSION_IMMUTABLE);
        }
        return type;
    }

    private PrdType requireType(Long prodTypeId) {
        PrdType type = prodTypeId == null ? null : prdTypeMapper.selectById(prodTypeId);
        if (type == null) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_NOT_FOUND);
        }
        return type;
    }

    private PrdFieldDef requireFieldDef(Long fieldId) {
        PrdFieldDef fieldDef = fieldId == null ? null : prdFieldDefMapper.selectById(fieldId);
        if (fieldDef == null) {
            throw new BizException(ErrorCode.FIELD_DEF_NOT_FOUND);
        }
        return fieldDef;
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
