package com.target.ufs.product.service.impl.version;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.response.version.VersionCompareVO;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.change.AurumProductChangeImpact;
import com.target.ufs.product.entity.change.AurumProductChangeItem;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.version.AurumProductVersion;
import com.target.ufs.product.mapper.version.AurumProductVersionMapper;
import com.target.ufs.product.service.version.ProductVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductVersionServiceImpl implements ProductVersionService {

    private final AurumProductVersionMapper productVersionMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<AurumProductVersion> listByProduct(Long productId) {
        return productVersionMapper.selectList(
                new LambdaQueryWrapper<AurumProductVersion>()
                        .eq(AurumProductVersion::getProductId, String.valueOf(productId))
                        .orderByDesc(AurumProductVersion::getCreatedAt));
    }

    /** M8：返回新建的 versionId */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSnapshot(AurumProduct product, AurumProductChange change,
                               List<AurumProductChangeItem> items, AurumProductChangeImpact impact,
                               Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        Long count = productVersionMapper.selectCount(
                new LambdaQueryWrapper<AurumProductVersion>()
                        .eq(AurumProductVersion::getProductId, product.getId().toString()));
        int versionNo = count == null ? 1 : count.intValue() + 1;

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("product", product);
        snapshot.put("change", change);
        snapshot.put("items", items);
        snapshot.put("impact", impact);

        AurumProductVersion version = new AurumProductVersion();
        version.setProductId(product.getId().toString());
        version.setVersionNo("V" + versionNo + "-" + UUID.randomUUID().toString().substring(0, 6));
        version.setVersionDesc(change.getReason());
        version.setChangeId(change.getId().toString());
        version.setSnapshotData(writeJson(snapshot));
        version.setCreatedBy(opId);
        version.setCreatedAt(now);
        version.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        version.setVersion(ProductConstants.INITIAL_VERSION);
        productVersionMapper.insert(version);

        return version.getId();
    }

    /**
     * P2：修复 null 被 String.valueOf 转成 "null" 导致虚假差异。
     * <p>原实现 {@code String.valueOf(baseMap.getOrDefault(k, ""))}：
     * 当 key 存在但 value 为 null 时，getOrDefault 返回 null（不是 ""），
     * String.valueOf(null) 得到字符串 "null"，与对侧空串比较时被判为不同，产生虚假 Diff。</p>
     * <p>修复：先用 {@link #normalize(Object)} 归一化（null → ""），再比较字符串。</p>
     */
    @Override
    public VersionCompareVO compare(Long versionId, Long baseVersionId) {
        AurumProductVersion current = productVersionMapper.selectById(versionId);
        if (current == null) throw new BizException(ErrorCodeEnum.VERSION_NOT_EXIST);

        AurumProductVersion base;
        if (baseVersionId != null) {
            base = productVersionMapper.selectById(baseVersionId);
            if (base == null) throw new BizException(ErrorCodeEnum.VERSION_BASE_NOT_EXIST);
        } else {
            base = productVersionMapper.selectOne(
                    new LambdaQueryWrapper<AurumProductVersion>()
                            .eq(AurumProductVersion::getProductId, current.getProductId())
                            .lt(AurumProductVersion::getId, versionId)
                            .orderByDesc(AurumProductVersion::getId)
                            .last("LIMIT 1"));
        }

        VersionCompareVO vo = new VersionCompareVO();
        VersionCompareVO.Version cv = new VersionCompareVO.Version();
        cv.setId(String.valueOf(current.getId()));
        cv.setVersionNo(current.getVersionNo());
        cv.setCreatedAt(current.getCreatedAt());
        vo.setCurrentVersion(cv);

        VersionCompareVO.Version bv = new VersionCompareVO.Version();
        if (base != null) {
            bv.setId(String.valueOf(base.getId()));
            bv.setVersionNo(base.getVersionNo());
            bv.setCreatedAt(base.getCreatedAt());
        }
        vo.setBaseVersion(bv);

        List<VersionCompareVO.Diff> diffs = new ArrayList<>();
        Map<String, Object> baseMap = parseSnapshot(base == null ? null : base.getSnapshotData());
        Map<String, Object> curMap = parseSnapshot(current.getSnapshotData());
        Set<String> keys = new LinkedHashSet<>();
        keys.addAll(baseMap.keySet());
        keys.addAll(curMap.keySet());

        for (String k : keys) {
            Object obRaw = baseMap.get(k);
            Object nvRaw = curMap.get(k);
            // P2：先归一化 null → ""，再比较，避免 "null" 字符串误判
            String ob = normalize(obRaw);
            String nv = normalize(nvRaw);
            if (!Objects.equals(ob, nv)) {
                VersionCompareVO.Diff d = new VersionCompareVO.Diff();
                d.setFieldName(k);
                d.setFieldLabel(k);
                d.setOldValue(ob);
                d.setNewValue(nv);
                diffs.add(d);
            }
        }
        vo.setDifferences(diffs);
        return vo;
    }

    /**
     * P2：null → ""，其余 → String.valueOf，避免 {@code String.valueOf(null)} = "null"。
     */
    private String normalize(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseSnapshot(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try { return objectMapper.readValue(json, Map.class); }
        catch (Exception e) { return Collections.emptyMap(); }
    }

    private String writeJson(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (Exception e) { return "{}"; }
    }
}
