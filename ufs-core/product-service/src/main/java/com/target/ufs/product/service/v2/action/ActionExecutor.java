package com.target.ufs.product.service.v2.action;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.service.v2.support.IdempotencyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 动作执行骨架（契约 03-§T01 伪代码的唯一实现）。
 *
 * <pre>
 * 幂等占位(独立提交) → 主事务[业务写 → 事件 → 审计] → 幂等置 SUCCESS → afterCommit 通知
 * </pre>
 *
 * <p>所有 ActionHandler 必须经本类执行，禁止在 Controller 里直接调用 Handler。</p>
 */
@Slf4j
@Service
public class ActionExecutor {

    private final Map<ProductActionCodeEnum, ActionHandler> handlers;
    private final IdempotencyService idempotencyService;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    public ActionExecutor(List<ActionHandler> handlerList,
                          IdempotencyService idempotencyService,
                          PlatformTransactionManager transactionManager,
                          ObjectMapper objectMapper) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(ActionHandler::action, Function.identity(), (a, b) -> a));
        this.idempotencyService = idempotencyService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.objectMapper = objectMapper;
    }

    public ActionResponse execute(ProductActionCodeEnum action, ActionRequest request) {
        validate(action, request);
        ActionHandler handler = handlers.get(action);
        if (handler == null) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("message", "动作尚未实现: " + action.getCode()));
        }
        String scope = request.getProductId() + ":" + action.getCode() + ":" + request.getIdempotencyKey();
        IdempotencyService.Check check = idempotencyService.begin(
                scope, request.getProductId(), action.getCode(), request);
        if (check.replay()) {
            return replay(check.responseJson(), action);
        }
        try {
            ActionResponse response = transactionTemplate.execute(status -> handler.handle(request));
            if (response == null) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        Map.of("message", "动作无返回: " + action.getCode()));
            }
            response.setOk(true);
            idempotencyService.markSuccess(scope, response);
            return response;
        } catch (RuntimeException e) {
            idempotencyService.markFailed(scope, e.getMessage());
            throw e;
        }
    }

    private ActionResponse replay(String json, ProductActionCodeEnum action) {
        if (json == null || json.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.IDEMPOTENCY_IN_PROGRESS);
        }
        try {
            ActionResponse r = objectMapper.readValue(json, ActionResponse.class);
            r.setReplayed(true);
            return r;
        } catch (Exception e) {
            log.warn("幂等响应反序列化失败 action={}", action.getCode(), e);
            throw new V2BizException(ErrorCodeEnum.IDEMPOTENCY_IN_PROGRESS);
        }
    }

    private void validate(ProductActionCodeEnum action, ActionRequest request) {
        if (request == null || request.getProductId() == null || request.getProductId().isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    fieldErrors("productId", "REQUIRED"));
        }
        if (request.getExpectedVersion() == null) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    fieldErrors("expectedVersion", "REQUIRED"));
        }
        if (request.getIdempotencyKey() == null || request.getIdempotencyKey().isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    fieldErrors("idempotencyKey", "REQUIRED"));
        }
        if (request.getIdempotencyKey().length() > 64) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    fieldErrors("idempotencyKey", "TOO_LONG"));
        }
        if (!ProductActionCodeEnum.isValid(action.getCode())) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    fieldErrors("actionCode", "UNKNOWN"));
        }
    }

    private Map<String, Object> fieldErrors(String field, String code) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("fieldCode", field);
        err.put("code", code);
        return Map.of("fieldErrors", List.of(err));
    }
}
