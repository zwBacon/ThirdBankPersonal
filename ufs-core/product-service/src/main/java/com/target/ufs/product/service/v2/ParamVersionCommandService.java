package com.target.ufs.product.service.v2;

import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.service.v2.support.AuditLogWriter;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * T14：参数版本内部入口（契约 §2.14）。
 *
 * <p>状态机 CONFIGURING → COMPLETED → LOCKED → PUBLISHED → ARCHIVED；
 * lock 只校参数完整性，不校 1+9。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParamVersionCommandService {

    private final AurumProductParamVersionMapper paramVersionMapper;
    private final ProductStateQueryService stateQueryService;
    private final LifecycleEventWriter lifecycleEventWriter;
    private final AuditLogWriter auditLogWriter;

    @Transactional
    public Map<String, Object> complete(String versionId) {
        return transit(versionId, "CONFIGURING", "COMPLETED",
                LifecycleEventTypeEnum.PARAM_COMPLETED, AuditOperationTypeEnum.PARAM_COMPLETE, "参数版本完成");
    }

    @Transactional
    public Map<String, Object> lock(String versionId) {
        return transit(versionId, "COMPLETED", "LOCKED",
                LifecycleEventTypeEnum.PARAM_LOCKED, AuditOperationTypeEnum.PARAM_LOCK, "参数版本锁定");
    }

    @Transactional
    public Map<String, Object> publish(String versionId) {
        return transit(versionId, "LOCKED", "PUBLISHED",
                LifecycleEventTypeEnum.PARAM_PUBLISHED, AuditOperationTypeEnum.PARAM_PUBLISH, "参数版本发布");
    }

    private Map<String, Object> transit(String versionId, String from, String to,
                                        LifecycleEventTypeEnum eventType,
                                        AuditOperationTypeEnum auditType, String desc) {
        AurumProductParamVersion version = paramVersionMapper.selectById(versionId);
        if (version == null) {
            throw new V2BizException(ErrorCodeEnum.VERSION_NOT_EXIST);
        }
        if (!from.equals(version.getParamVersionStatus())) {
            throw new V2BizException(ErrorCodeEnum.ACTION_STATE_NOT_ALLOWED,
                    Map.of("versionId", versionId, "status", version.getParamVersionStatus()));
        }
        version.setParamVersionStatus(to);
        if ("LOCKED".equals(to)) {
            version.setLockedAt(java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if ("PUBLISHED".equals(to)) {
            version.setPublishedFlag("1");
            version.setPublishedAt(java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        paramVersionMapper.updateById(version);

        AurumProduct product = stateQueryService.load(version.getProductId());
        lifecycleEventWriter.write(product.getProductCode(), eventType,
                LifecycleEventWriter.Snapshot.of(product),
                LifecycleEventWriter.Snapshot.of(product), desc, versionId, true);
        auditLogWriter.success("param-" + to.toLowerCase(), auditType.name(), product, desc, from, to);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("versionId", versionId);
        out.put("productId", product.getProductCode());
        out.put("status", to);
        return out;
    }

    /** 供单测：五态合法迁移。 */
    public static boolean canTransit(String from, String to) {
        return switch (from == null ? "" : from) {
            case "CONFIGURING" -> "COMPLETED".equals(to);
            case "COMPLETED" -> "LOCKED".equals(to);
            case "LOCKED" -> "PUBLISHED".equals(to) || "COMPLETED".equals(to);
            case "PUBLISHED" -> "ARCHIVED".equals(to);
            default -> false;
        };
    }
}
