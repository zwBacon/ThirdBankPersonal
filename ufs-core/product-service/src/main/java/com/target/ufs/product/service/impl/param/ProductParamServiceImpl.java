package com.target.ufs.product.service.impl.param;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.constants.ProductStateConstants;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;
import com.target.ufs.product.common.enums.ParamScopeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.param.ProductParamSaveRequest;
import com.target.ufs.product.dto.response.param.ProductParamVO;
import com.target.ufs.product.entity.param.AurumProductParam;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.param.AurumProductParamMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.param.ProductParamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductParamServiceImpl implements ProductParamService {

    private final AurumProductParamMapper paramMapper;
    private final AurumProductParamVersionMapper versionMapper;
    private final AurumProductMapper productMapper;
    private final ObjectMapper objectMapper;

    @Override
    public ProductParamVO getByProduct(Long productId) {
        return toVO(productId, listParams(productId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveParams(ProductParamSaveRequest request, Long operatorId) {
        String productId = String.valueOf(request.getProductId());
        paramMapper.delete(new LambdaQueryWrapper<AurumProductParam>()
                .eq(AurumProductParam::getProductId, productId));

        if (CollectionUtils.isEmpty(request.getParams())) return;

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        for (ProductParamSaveRequest.ParamItem item : request.getParams()) {
            AurumProductParam param = new AurumProductParam();
            param.setProductId(productId);
            param.setParamGroup(item.getParamGroup());
            param.setParamKey(item.getParamKey());
            param.setParamLabel(item.getParamLabel());
            param.setParamValue(item.getParamValue());
            param.setParamType(item.getParamType());
            param.setSortOrder(item.getSortOrder());
            // P4：BoolStrEnum.toBoolSafe 对 null 返回 false，与 Boolean.parseBoolean(null) 等价
            param.setRequiredFlag(BoolStrEnum.toBoolSafe(item.getRequiredFlag())
                    ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
            param.setCreatedBy(opId);
            param.setCreatedAt(now);
            param.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            param.setVersion(ProductConstants.INITIAL_VERSION);
            paramMapper.insert(param);
        }
        snapshot(productId, changeTypeOf(productId), operatorId, null);
    }

    @Override
    public List<AurumProductParamVersion> listVersions(Long productId) {
        return versionMapper.selectList(new LambdaQueryWrapper<AurumProductParamVersion>()
                .eq(AurumProductParamVersion::getProductId, String.valueOf(productId))
                .orderByDesc(AurumProductParamVersion::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long productId, Long versionId, Long operatorId) {
        AurumProductParamVersion target = versionId == null ? latestVersion(productId) : getVersion(versionId);
        if (!String.valueOf(productId).equals(target.getProductId())) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        }
        List<AurumProductParamVersion> all = listVersions(productId);
        String now = ProductDateRangeUtils.nowStr();
        for (AurumProductParamVersion v : all) {
            if (target.getId().equals(v.getId())) {
                v.setPublishedFlag(BoolStrEnum.TRUE.getCode());
                v.setPublishedAt(now);
                versionMapper.updateById(v);
            } else if (BoolStrEnum.TRUE.getCode().equals(v.getPublishedFlag())) {
                v.setPublishedFlag(BoolStrEnum.FALSE.getCode());
                versionMapper.updateById(v);
            }
        }
        return target.getId();
    }

    @Override
    public AurumProductParamVersion getVersion(Long versionId) {
        AurumProductParamVersion v = versionMapper.selectById(versionId);
        if (v == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        return v;
    }

    @Override
    public ProductParamVO getVersionParams(Long versionId) {
        AurumProductParamVersion v = getVersion(versionId);
        return toVO(Long.valueOf(v.getProductId()), readSnapshot(v.getParamSnapshot()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long rollback(Long productId, Long versionId, Long operatorId) {
        AurumProductParamVersion v = getVersion(versionId);
        if (!String.valueOf(productId).equals(v.getProductId())) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        }
        List<AurumProductParam> snapshot = readSnapshot(v.getParamSnapshot());
        paramMapper.delete(new LambdaQueryWrapper<AurumProductParam>()
                .eq(AurumProductParam::getProductId, String.valueOf(productId)));
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        for (AurumProductParam s : snapshot) {
            AurumProductParam param = new AurumProductParam();
            param.setProductId(String.valueOf(productId));
            param.setParamGroup(s.getParamGroup());
            param.setParamKey(s.getParamKey());
            param.setParamLabel(s.getParamLabel());
            param.setParamValue(s.getParamValue());
            param.setParamType(s.getParamType());
            param.setSortOrder(s.getSortOrder());
            param.setRequiredFlag(s.getRequiredFlag());
            param.setParamScope(s.getParamScope());
            param.setCreatedBy(opId);
            param.setCreatedAt(now);
            param.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            param.setVersion(ProductConstants.INITIAL_VERSION);
            paramMapper.insert(param);
        }
        return snapshot(String.valueOf(productId), ProductStateConstants.SNAPSHOT_ROLLBACK, operatorId,
                v.getVersionLabel());
    }

    private AurumProductParamVersion latestVersion(Long productId) {
        List<AurumProductParamVersion> list = versionMapper.selectList(
                new LambdaQueryWrapper<AurumProductParamVersion>()
                        .eq(AurumProductParamVersion::getProductId, String.valueOf(productId))
                        .orderByDesc(AurumProductParamVersion::getVersionNo)
                        .last("LIMIT 1"));
        if (CollectionUtils.isEmpty(list)) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        return list.get(0);
    }

    private ProductParamVO toVO(Long productId, List<AurumProductParam> params) {
        ProductParamVO vo = new ProductParamVO();
        vo.setProductId(productId);
        // C 档：ParamScopeEnum.INHERITED / CUSTOM
        vo.setInherited(params.stream()
                .filter(p -> ParamScopeEnum.INHERITED.getCode().equals(p.getParamScope()))
                .collect(Collectors.toList()));
        vo.setCustom(params.stream()
                .filter(p -> ParamScopeEnum.CUSTOM.getCode().equals(p.getParamScope()))
                .collect(Collectors.toList()));
        return vo;
    }

    private List<AurumProductParam> listParams(Long productId) {
        return paramMapper.selectList(
                new LambdaQueryWrapper<AurumProductParam>()
                        .eq(AurumProductParam::getProductId, String.valueOf(productId))
                        .orderByAsc(AurumProductParam::getSortOrder));
    }

    private String changeTypeOf(String productId) {
        AurumProduct p = productMapper.selectById(productId);
        if (p == null || p.getLifecycleStage() == null) return ProductStateConstants.SNAPSHOT_CURRENT;
        String stage = p.getLifecycleStage();
        if (LifecycleStageEnum.ON_SALE.getCode().equals(stage)
                || LifecycleStageEnum.IN_FORCE.getCode().equals(stage)) {
            return ProductStateConstants.SNAPSHOT_CHANGE;
        }
        return ProductStateConstants.SNAPSHOT_CURRENT;
    }

    private Long snapshot(String productId, String snapshotType, Long operatorId, String fromVersionLabel) {
        List<AurumProductParam> params = listParams(Long.valueOf(productId));
        AurumProductParamVersion v = new AurumProductParamVersion();
        v.setProductId(productId);
        long existing = versionMapper.selectCount(new LambdaQueryWrapper<AurumProductParamVersion>()
                .eq(AurumProductParamVersion::getProductId, productId));
        v.setVersionNo((int) existing + 1);
        v.setVersionLabel("v" + (existing + 1));
        v.setSnapshotType(snapshotType);
        v.setPublishedFlag(BoolStrEnum.FALSE.getCode());
        v.setReferenceChangeId(fromVersionLabel);
        try {
            v.setParamSnapshot(objectMapper.writeValueAsString(params));
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCodeEnum.SYSTEM_ERROR);
        }
        versionMapper.insert(v);
        return v.getId();
    }

    private List<AurumProductParam> readSnapshot(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<AurumProductParam>>() {
            });
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCodeEnum.SYSTEM_ERROR);
        }
    }
}
