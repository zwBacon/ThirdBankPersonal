package com.target.ydbank.config.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.platform.dto.ParamUpdateDTO;
import com.target.ydbank.config.platform.dto.ParamVO;
import com.target.ydbank.config.platform.entity.PltParam;
import com.target.ydbank.config.platform.mapper.PltParamMapper;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import lombok.extern.java.Log;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 参数管理实现。
 * <p>
 * 依据《平台能力》9.4：参数键不可改、值可改，变更留审计（update_by / update_time）；
 * 模块隔离由数据范围拦截器自动追加 module_code 条件，超管跨模块查看走显式旁路（R-021）。
 */
@Slf4j
@Service
public class PlatformParamServiceImpl implements PlatformParamService {

    /** 修改参数值幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PLATFORM_PARAM_UPDATE";

    /** 布尔型参数的合法取值 */
    private static final Set<String> BOOLEAN_VALUES = Set.of("1", "0", "TRUE", "FALSE");

    private final PltParamMapper pltParamMapper;

    private final StringRedisTemplate redisTemplate;

    public PlatformParamServiceImpl(PltParamMapper pltParamMapper, StringRedisTemplate redisTemplate) {
        this.pltParamMapper = pltParamMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<ParamVO> list(String moduleCode) {
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> pltParamMapper.selectList(
                        Wrappers.<PltParam>lambdaQuery().orderByAsc(PltParam::getSortNo).orderByAsc(PltParam::getId)))
                .stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ParamVO updateValue(Long paramId, ParamUpdateDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            PltParam existing = requireParam(paramId);
            if (existing.getEditableFlag() != null && existing.getEditableFlag() == 0) {
                throw new BizException(ErrorCode.PARAM_READONLY);
            }
            validateValue(existing, dto.getParamValue());
            int rows = pltParamMapper.updateValue(paramId, dto.getParamValue(), dto.getVersion(),
                    UserContextHolder.get());
            if (rows == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            existing.setParamValue(dto.getParamValue());
            existing.setVersion(dto.getVersion() + 1);
            return toVO(existing);
        });
    }

    @Override
    public String getValue(String paramKey) {
        if (!StringUtils.hasText(paramKey)) {
            log.info("getValue paramKey is empty:{}", paramKey);
            throw new BizException(ErrorCode.PARAM_MISSING);
        }
        PltParam param = pltParamMapper.selectOne(Wrappers.<PltParam>lambdaQuery()
                .eq(PltParam::getParamKey, paramKey)
                .eq(PltParam::getStatus, "ENABLED"));
        return param == null ? null : param.getParamValue();
    }

    /**
     * 参数值校验：按参数类型校验取值，非法值拒绝落库。
     */
    private void validateValue(PltParam param, String value) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        String type = param.getParamType() == null ? "TEXT" : param.getParamType().toUpperCase(Locale.ROOT);
        String trimmed = value.trim().toUpperCase(Locale.ROOT);
        switch (type) {
            case "BOOLEAN" -> {
                if (!BOOLEAN_VALUES.contains(trimmed)) {
                    throw new BizException(ErrorCode.PARAM_VALUE_INVALID);
                }
            }
            case "NUMBER" -> {
                try {
                    new BigDecimal(value.trim());
                } catch (NumberFormatException ex) {
                    throw new BizException(ErrorCode.PARAM_VALUE_INVALID);
                }
            }
            case "DATE" -> {
                try {
                    LocalDate.parse(value.trim());
                } catch (RuntimeException ex) {
                    throw new BizException(ErrorCode.PARAM_VALUE_INVALID);
                }
            }
            default -> {
                // TEXT 等自由文本不做格式校验
            }
        }
    }

    private PltParam requireParam(Long paramId) {
        PltParam param = paramId == null ? null : pltParamMapper.selectById(paramId);
        if (param == null) {
            throw new BizException(ErrorCode.PARAM_NOT_FOUND);
        }
        return param;
    }

    private ParamVO toVO(PltParam param) {
        ParamVO vo = new ParamVO();
        vo.setId(param.getId());
        vo.setModuleCode(param.getModuleCode());
        vo.setParamKey(param.getParamKey());
        vo.setParamName(param.getParamName());
        vo.setParamValue(param.getParamValue());
        vo.setDefaultValue(param.getDefaultValue());
        vo.setParamType(param.getParamType());
        vo.setValueOptions(param.getValueOptions());
        vo.setEditableFlag(param.getEditableFlag());
        vo.setSortNo(param.getSortNo());
        vo.setStatus(param.getStatus());
        vo.setRemark(param.getRemark());
        vo.setVersion(param.getVersion());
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
