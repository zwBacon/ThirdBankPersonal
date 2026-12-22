package com.target.ufs.product.service.v2.action;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.common.util.DictCompatMapper;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.v2.ProductStateQueryService;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import com.target.ufs.product.service.v2.guard.GuardRule;
import com.target.ufs.product.service.v2.support.AuditLogWriter;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import com.target.ufs.product.service.v2.support.OptimisticLockSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 动作公共能力：加载、guard、CAS、事件、审计、响应组装。
 *
 * <p>22 个 Handler 只写各自业务分支，其余全部走这里，保证口径唯一。</p>
 */
@Component
@RequiredArgsConstructor
public class ActionSupport {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter CODE_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ProductStateQueryService stateQueryService;
    private final AurumProductMapper productMapper;
    private final AurumApprovalInstanceMapper approvalInstanceMapper;
    private final OptimisticLockSupport lockSupport;
    private final GuardEvaluator guardEvaluator;
    private final LifecycleEventWriter lifecycleEventWriter;
    private final AuditLogWriter auditLogWriter;
    private final UserContext userContext;
    private final ObjectMapper objectMapper;

    // ==================== 加载 / 校验 ====================

    public AurumProduct load(String productId) {
        return stateQueryService.load(productId);
    }

    public AurumProductParamVersion loadParamVersion(String versionId) {
        return stateQueryService.loadParamVersion(versionId);
    }

    public GuardContext context(AurumProduct p) {
        return stateQueryService.buildContext(p);
    }

    public void assertVersion(Integer expected, AurumProduct p) {
        lockSupport.assertVersion(expected, p);
    }

    /** guard 不通过 → P01100，data 带 ok=false / version / guardErrors。 */
    public void requireAllowed(ProductActionCodeEnum action, GuardContext ctx, AurumProduct p) {
        List<GuardRule.Violation> violations = guardEvaluator.evaluate(action, ctx);
        if (violations.isEmpty()) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ok", false);
        data.put("version", p.getVersion());
        data.put("guardErrors", violations);
        throw new V2BizException(ErrorCodeEnum.GUARD_FAILED, data);
    }

    /** 乐观锁 CAS：失败回 P01004 + 最新六组状态。 */
    public void cas(AurumProduct p) {
        int rows = productMapper.updateById(p);
        if (rows == 0) {
            AurumProduct latest = stateQueryService.load(p.getProductCode());
            throw new V2BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED,
                    lockSupport.conflictData(latest, latest.getVersion()));
        }
    }

    /** 强制产生一次产品行更新，保证动作后 version 递增。 */
    public void touch(AurumProduct p) {
        p.setLastOperatedAt(now());
    }

    // ==================== 事件 / 审计 ====================

    public String event(AurumProduct p, LifecycleEventWriter.Snapshot from,
                        LifecycleEventTypeEnum type, String actionName, String remark) {
        lifecycleEventWriter.write(p.getProductCode(), type, from,
                LifecycleEventWriter.Snapshot.of(p), actionName, remark, true);
        return "EV" + System.currentTimeMillis();
    }

    public void audit(ProductActionCodeEnum action, AuditOperationTypeEnum type, AurumProduct p,
                      String desc, String oldValue, String newValue) {
        auditLogWriter.success(action.getCode(), type.name(), p, desc, oldValue, newValue);
    }

    // ==================== 审批实例 ====================

    public AurumApprovalInstance createApproval(AurumProduct p, String approvalType,
                                                String title, ActionRequest req) {
        AurumApprovalInstance inst = new AurumApprovalInstance();
        inst.setInstanceCode("AP" + LocalDateTime.now().format(CODE_TS)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        inst.setBizType(approvalType);
        inst.setBizId(p.getProductCode());
        inst.setBizTitle(title);
        inst.setProductId(p.getProductCode());
        inst.setBizCode("BIZ-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-001");
        inst.setApprovalType(approvalType);
        inst.setStatus("PENDING");
        inst.setUrgency(DictCompatMapper.normalizeUrgency(str(req, "urgency")));
        inst.setFlowId(str(req, "flowId"));
        inst.setSubmitterId(userContext.getOperatorIdStr());
        inst.setSubmitterName(userContext.getOperatorName());
        inst.setSubmittedAt(now());
        approvalInstanceMapper.insert(inst);
        return inst;
    }

    public Map<String, Object> approvalRef(AurumApprovalInstance inst) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("instanceId", inst.getInstanceCode());
        m.put("instanceCode", inst.getInstanceCode());
        m.put("approvalType", inst.getApprovalType());
        m.put("status", inst.getStatus());
        return m;
    }

    // ==================== 响应 ====================

    public ActionResponse response(AurumProduct p) {
        return ActionResponse.builder()
                .ok(true)
                .replayed(false)
                .version(p.getVersion())
                .state(stateQueryService.toLite(p))
                .guardErrors(List.of())
                .build();
    }

    // ==================== 参数 ====================

    public String str(ActionRequest req, String key) {
        if (req == null || req.getParams() == null) {
            return null;
        }
        Object v = req.getParams().get(key);
        return v == null ? null : String.valueOf(v);
    }

    public String required(ActionRequest req, String key) {
        String v = str(req, key);
        if (v == null || v.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, fieldErrors(key, "REQUIRED"));
        }
        return v;
    }

    public BigDecimal decimal(ActionRequest req, String key) {
        String v = str(req, key);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(v.trim());
        } catch (NumberFormatException e) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, fieldErrors(key, "INVALID_NUMBER"));
        }
    }

    public List<String> list(ActionRequest req, String key) {
        if (req == null || req.getParams() == null) {
            return List.of();
        }
        Object v = req.getParams().get(key);
        if (!(v instanceof List<?> raw)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (Object o : raw) {
            if (o != null && !String.valueOf(o).isBlank()) {
                out.add(String.valueOf(o));
            }
        }
        return out;
    }

    /** 参数版本：请求优先，其次产品当前版本。 */
    public String paramVersionId(ActionRequest req, AurumProduct p) {
        String v = str(req, "paramVersionId");
        return v != null && !v.isBlank() ? v : p.getCurrentParamVersionId();
    }

    /** 校验参数版本状态；不满足抛 P01101。 */
    public AurumProductParamVersion requireParamStatus(String versionId, String expected) {
        AurumProductParamVersion v = loadParamVersion(versionId);
        if (v == null) {
            throw new V2BizException(ErrorCodeEnum.VERSION_NOT_EXIST);
        }
        if (!expected.equals(v.getParamVersionStatus())) {
            throw new V2BizException(ErrorCodeEnum.ACTION_STATE_NOT_ALLOWED,
                    Map.of("paramVersionId", versionId, "status", v.getParamVersionStatus()));
        }
        return v;
    }

    public Map<String, Object> fieldErrors(String field, String code) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("fieldCode", field);
        err.put("code", code);
        return Map.of("fieldErrors", List.of(err));
    }

    // ==================== 工具 ====================

    public String now() {
        return LocalDateTime.now().format(TS);
    }

    public BigDecimal num(String v) {
        return v == null || v.isBlank() ? BigDecimal.ZERO : new BigDecimal(v);
    }

    public String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public String money(String v) {
        return money(num(v));
    }

    public ObjectMapper objectMapper() {
        return objectMapper;
    }

    public UserContext userContext() {
        return userContext;
    }

    public ProductStateQueryService stateQueryService() {
        return stateQueryService;
    }
}
