package com.target.ufs.product.service.v2.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.config.IdempotencyRecord;
import com.target.ufs.product.mapper.config.IdempotencyRecordMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 幂等服务。
 *
 * <p>作用域：{@code {productId}:{action}:{clientKey}}，唯一索引 {@code uk_aurum_idempotency_key}。</p>
 * <p>事务：本类方法<b>不开事务</b>，每条 mapper 调用自动提交，等价于 REQUIRES_NEW，
 * 避免与业务事务一起回滚导致幂等占位丢失。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";
    public static final String ARCHIVED = "ARCHIVED";

    private final IdempotencyRecordMapper mapper;
    private final ObjectMapper objectMapper;

    /** 占位/回放结果。 */
    public record Check(boolean replay, String responseJson) {
    }

    /**
     * 占位或回放。
     *
     * @throws V2BizException P01103（同 key 不同 body）/ P01104（在途）
     */
    public Check begin(String scopeKey, String productId, String action, Object body) {
        String hash = sha256(body);
        IdempotencyRecord existing = find(scopeKey);
        if (existing == null) {
            IdempotencyRecord r = new IdempotencyRecord();
            r.setIdempotencyKey(scopeKey);
            r.setProductId(productId);
            r.setAction(action);
            r.setRequestHash(hash);
            r.setStatus(IN_PROGRESS);
            try {
                mapper.insert(r);
                return new Check(false, null);
            } catch (DuplicateKeyException e) {
                existing = find(scopeKey);
            }
        }
        if (existing == null) {
            // 极端并发下仍抢不到，按在途处理
            throw new V2BizException(ErrorCodeEnum.IDEMPOTENCY_IN_PROGRESS);
        }
        if (SUCCESS.equals(existing.getStatus())) {
            if (!hash.equals(existing.getRequestHash())) {
                throw new V2BizException(ErrorCodeEnum.IDEMPOTENCY_CONFLICT);
            }
            return new Check(true, existing.getResponseJson());
        }
        if (IN_PROGRESS.equals(existing.getStatus())) {
            throw new V2BizException(ErrorCodeEnum.IDEMPOTENCY_IN_PROGRESS);
        }
        // FAILED / ARCHIVED：允许重试，重置占位
        IdempotencyRecord update = new IdempotencyRecord();
        update.setId(existing.getId());
        update.setStatus(IN_PROGRESS);
        update.setRequestHash(hash);
        update.setVersion(existing.getVersion());
        mapper.updateById(update);
        return new Check(false, null);
    }

    /** 业务成功后回写响应（独立提交）。 */
    public void markSuccess(String scopeKey, Object response) {
        IdempotencyRecord r = find(scopeKey);
        if (r == null) {
            log.warn("幂等记录不存在，跳过 markSuccess: {}", scopeKey);
            return;
        }
        IdempotencyRecord update = new IdempotencyRecord();
        update.setId(r.getId());
        update.setStatus(SUCCESS);
        try {
            update.setResponseJson(objectMapper.writeValueAsString(response));
        } catch (Exception e) {
            log.warn("幂等响应序列化失败: {}", scopeKey, e);
        }
        update.setVersion(r.getVersion());
        mapper.updateById(update);
    }

    /** 业务失败后置 FAILED，允许同一 key 重试。 */
    public void markFailed(String scopeKey, String errorMsg) {
        IdempotencyRecord r = find(scopeKey);
        if (r == null) {
            return;
        }
        IdempotencyRecord update = new IdempotencyRecord();
        update.setId(r.getId());
        update.setStatus(FAILED);
        update.setResponseJson(errorMsg);
        update.setVersion(r.getVersion());
        mapper.updateById(update);
    }

    /** 7 天归档（由定时任务调用，T22 接入调度）。 */
    public int archiveExpired() {
        return mapper.archiveExpired();
    }

    /** 崩溃遗留 IN_PROGRESS 置 FAILED（由定时任务调用）。 */
    public int failStale() {
        return mapper.failStale();
    }

    private IdempotencyRecord find(String scopeKey) {
        return mapper.selectOne(Wrappers.<IdempotencyRecord>lambdaQuery()
                .eq(IdempotencyRecord::getIdempotencyKey, scopeKey)
                .last("limit 1"));
    }

    private String sha256(Object body) {
        try {
            ObjectMapper canonical = objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            byte[] bytes = canonical.writeValueAsString(body).getBytes(StandardCharsets.UTF_8);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException | com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("幂等请求体摘要失败", e);
        }
    }
}
