package com.target.ufs.product.service.impl.product;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.constants.RedisKeyPrefix;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.product.NextCodeResp;
import com.target.ufs.product.mapper.product.AurumProductCodeSeqMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 产品编码生成 / 预占服务（v2.1.0 加固版）。
 *
 * <p><b>v2.1.0 加固要点</b>：</p>
 * <ol>
 *   <li><b>双层序列</b>：Redis INCR 为主；Redis 不可用时降级到 {@code aurum_product_code_seq}（PG 的 ON CONFLICT 原子）</li>
 *   <li><b>预占降级</b>：Redis 不可用时 {@link #assertReserved} 跳过校验，靠 DB 唯一索引兜底</li>
 *   <li><b>单调性告警</b>：同一天 INCR 返回值若小于本地已见最大值，打 WARN（疑似缓存被篡改）</li>
 *   <li><b>预警阈值</b>：序列超过 {@code nextCodeWarnThreshold} 打 WARN；超过 {@code nextCodeMaxSeqPerDay} 抛 P24001</li>
 *   <li><b>唯一索引兜底</b>：{@code createProduct}/{@code copyProduct} 需捕获 DuplicateKeyException → P01002</li>
 * </ol>
 *
 * <p><b>编码格式（保持不变）</b>：{@code PRD + {typePrefix} + yyyyMMdd + 3位字母(哈希) + 3位序列}</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductCodeService {

    private static final String SEQ_KEY_PREFIX = "code:seq:";

    private final StringRedisTemplate redis;
    private final ProductBizProperties props;
    private final AurumProductCodeSeqMapper codeSeqMapper;

    private static final int CODE_CIPHER_NUMBER = 71;

    private static final char[] UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    /** 本地单调性观察：date → 已见过的最大 seq。多实例下各自独立，仅用于告警而非强一致 */
    private final ConcurrentHashMap<String, Long> localMaxSeq = new ConcurrentHashMap<>();

    /**
     * 生成 / 预占产品编码。
     */
    public NextCodeResp generate(String productType, boolean reserve) {
        String code = buildCode(productType);
        if (!reserve) {
            return NextCodeResp.of(code, false, null, null);
        }
        return doReserve(productType, code, props.getNextCodeMaxRetries());
    }

    /**
     * 校验前端回传的 productCode 是否为有效预占记录。
     *
     * <p><b>v2.6 语义</b>：只校验、<b>不删除</b>。预占记录在产品创建成功后由
     * {@link #release(String)} 释放；创建失败时保留，避免一次失败就作废编码、白耗当日序列。</p>
     *
     * <p><b>降级行为</b>：Redis 整体不可用且 {@code nextCodeFallbackEnabled=true} 时跳过校验，
     * 靠 {@code createProduct} 的唯一索引兜底。</p>
     *
     * @throws BizException {@code P24002} 预占不存在 / 已过期
     */
    public void assertReserved(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_EXPIRED);
        }
        String key = RedisKeyPrefix.reserveCode(productCode);
        try {
            Boolean exists = redis.hasKey(key);
            if (!Boolean.TRUE.equals(exists)) {
                throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_EXPIRED);
            }
        } catch (BizException be) {
            throw be;
        } catch (Exception e) {
            if (!props.isNextCodeFallbackEnabled()) {
                log.error("[ProductCode] Redis 不可用且降级关闭：code={}", productCode, e);
                throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_EXPIRED);
            }
            log.warn("[ProductCode] Redis 不可用，预占校验降级跳过。code={}, err={}",
                productCode, e.getMessage());
        }
    }

    /**
     * 释放预占（幂等）。
     *
     * <p>仅在<b>产品创建成功之后</b>调用（事务 afterCommit），编码已落库占位，Redis 预占即可回收。</p>
     */
    public void release(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            return;
        }
        try {
            redis.delete(RedisKeyPrefix.reserveCode(productCode));
            log.info("[ProductCode] 预占已释放：code={}", productCode);
        } catch (Exception e) {
            // 释放失败不影响主流程：key 会按 TTL 自然过期
            log.warn("[ProductCode] 释放预占失败（按 TTL 兜底）：code={}, err={}", productCode, e.getMessage());
        }
    }

    // ==================== 私有 ====================

    private NextCodeResp doReserve(String productType, String code, int maxRetries) {
        long ttl = props.getNextCodeReserveTtl();
        for (int i = 0; i < maxRetries; i++) {
            String currentCode = (i == 0) ? code : buildCode(productType);
            String key = RedisKeyPrefix.reserveCode(currentCode);
            Boolean ok;
            try {
                ok = redis.opsForValue().setIfAbsent(key, "1", ttl, TimeUnit.SECONDS);
            } catch (Exception e) {
                // Redis 不可用：降级为"不预占"，返回 reserved=false
                if (!props.isNextCodeFallbackEnabled()) {
                    log.error("[ProductCode] Redis SETNX 失败且降级关闭：type={}", productType, e);
                    throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
                }
                log.warn("[ProductCode] Redis SETNX 失败，降级为不预占。type={}, code={}, err={}",
                    productType, currentCode, e.getMessage());
                return NextCodeResp.of(currentCode, false, null, null);
            }
            if (Boolean.TRUE.equals(ok)) {
                String expireAt = ProductDateRangeUtils.format(
                    LocalDateTime.now().plusSeconds(ttl));
                String aliveTimes = Long.toString(ttl - 10);
                return NextCodeResp.of(currentCode, true, expireAt, aliveTimes);
            }
        }
        log.error("[ProductCode] 预占失败，重试 {} 次仍冲突：productType={}", maxRetries, productType);
        throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
    }

    /**
     * 构建编码：{@code PRD + {typePrefix} + yyyyMMdd + 3 位大写英文 + 3 位序号}。
     */
    private String buildCode(String productType) {
        String typePrefix = typePrefixOf(productType);
        String date = ProductDateRangeUtils.todayStr();            // yyyyMMdd
        long seq = nextSeqWithFallback(date);

        if (seq > props.getNextCodeMaxSeqPerDay()) {
            log.error("[ProductCode] 当日产品编码序号已超上限【{}】，不可再创建：date={}",
                props.getNextCodeMaxSeqPerDay(), date);
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
        }
        if (seq >= props.getNextCodeWarnThreshold()) {
            log.warn("[ProductCode] 当日编码序列已接近上限：date={}, seq={}, threshold={}",
                date, seq, props.getNextCodeWarnThreshold());
        }

        String randomSalt = randomSalt(8);
        String cipher = encryptToLetters(CODE_CIPHER_NUMBER, randomSalt);
        return props.getNextCodeSeqPrefix() + typePrefix + date + cipher + String.format("%03d", seq);
    }

    /**
     * 序列获取：Redis INCR 优先，失败降级到 DB。
     * <p>同时执行本地单调性校验，若 INCR 返回值小于已见最大值则打 WARN（疑似缓存被 SET 篡改）。</p>
     */
    private long nextSeqWithFallback(String date) {
        String seqKey = SEQ_KEY_PREFIX + date;
        try {
            Long seq = redis.opsForValue().increment(seqKey);
            if (seq != null && seq == 1L) {
                // 当日首次创建，挂 2 天过期
                redis.expire(seqKey, 2, TimeUnit.DAYS);
            }
            if (seq != null) {
                // 单调性校验（仅告警，不阻断）
                Long prevMax = localMaxSeq.get(date);
                if (prevMax != null && seq < prevMax) {
                    log.warn("[ProductCode] 序列疑似被篡改：date={}, 本次seq={}, 本地已见最大seq={}",
                        date, seq, prevMax);
                }
                localMaxSeq.merge(date, seq, Math::max);
                return seq;
            }
            log.warn("[ProductCode] Redis INCR 返回 null，降级到 DB。date={}", date);
        } catch (Exception e) {
            log.error("[ProductCode] Redis INCR 失败，降级到 DB。date={}, err={}", date, e.getMessage());
        }

        if (!props.isNextCodeFallbackEnabled()) {
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
        }
        // 降级路径
        try {
            codeSeqMapper.upsertAndIncrement(date);
            Long seq = codeSeqMapper.selectSeq(date);
            if (seq == null) {
                throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
            }
            log.warn("[ProductCode] 已降级到 DB sequence：date={}, seq={}", date, seq);
            return seq;
        } catch (BizException be) {
            throw be;
        } catch (Exception e) {
            log.error("[ProductCode] DB sequence 降级失败：date={}, err={}", date, e.getMessage(), e);
            throw new BizException(ErrorCodeEnum.PRODUCT_CODE_RESERVE_FAILED);
        }
    }

    private String encryptToLetters(int number, String salt) {
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-256")
                .digest((number + ":" + salt).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
        StringBuilder sb = new StringBuilder(3);
        for (int i = 0; i < 3; i++) {
            sb.append(UPPER[(digest[i] & 0xFF) % 26]);
        }
        return sb.toString();
    }

    private String randomSalt(int length) {
        final String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private String typePrefixOf(String productType) {
        if (productType == null) return "XX";
        return switch (productType) {
            case "FIXED_DEPOSIT" -> "FD";
            case "CURRENT_DEPOSIT" -> "CD";
            case "LARGE_CERTIFICATE" -> "LC";
            case "STRUCTURED_DEPOSIT" -> "SD";
            case "CALL_DEPOSIT" -> "CL";
            case "AGREEMENT_DEPOSIT" -> "AG";
            default -> "XX";
        };
    }
}
