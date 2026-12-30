package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/**
 * 取数脚本执行器：统一执行内置脚本，并施加治理约束。
 * <p>
 * 依据 R-029：仅执行已注册内置脚本（SELECT + 白名单表 + 参数绑定），
 * 结果行数上限 {@link #MAX_OUTPUT_FIELDS}、执行超时 {@link #TIMEOUT_MILLIS}；
 * 依据 R-030：参数只接受声明编码且取值受限，禁止拼接或传入 SQL 片段。
 * 依据《全局规约》6.6，脚本调用全程写审计日志（logger {@code DOC_SCRIPT_AUDIT}）。
 */
@Component
public class DocScriptExecutor {

    /** 脚本审计日志 */
    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("DOC_SCRIPT_AUDIT");

    /** 单次脚本执行超时时间（毫秒） */
    static final long TIMEOUT_MILLIS = 3000L;

    /** 单次脚本输出字段上限，超出部分截断 */
    static final int MAX_OUTPUT_FIELDS = 200;

    /** 允许脚本访问的数据表白名单（R-029） */
    static final Set<String> ALLOWED_TABLES = Set.of(
            "prd_type", "prd_field_def", "prd_attach_type", "prd_catalog",
            "prd_product", "prd_product_ext", "prd_gen_detail");

    /** 参数取值白名单：字母数字、汉字、常用标点与空格，长度不超过 128 */
    private static final Pattern SAFE_VALUE = Pattern.compile("[\\p{L}\\p{N}_.:\\-\\s/]{0,128}");

    /** SQL 关键字与注释片段，命中即判定为自由输入 SQL */
    private static final Pattern SQL_FRAGMENT = Pattern.compile(
            "(?i).*(\\bselect\\b|\\binsert\\b|\\bupdate\\b|\\bdelete\\b|\\bdrop\\b|\\balter\\b|"
                    + "\\btruncate\\b|\\bunion\\b|\\bexec\\b|--|/\\*|;).*");

    private final DocScriptRegistry docScriptRegistry;

    public DocScriptExecutor(DocScriptRegistry docScriptRegistry) {
        this.docScriptRegistry = docScriptRegistry;
    }

    /**
     * 执行取数脚本并返回字段值集合。
     */
    public Map<String, String> execute(String scriptCode, Map<String, String> params) {
        DocDataScript script = docScriptRegistry.require(scriptCode);
        assertWhitelistedTables(script);
        Map<String, String> safeParams = validateParams(script, params);
        long startTime = System.currentTimeMillis();
        try {
            Map<String, String> result = CompletableFuture
                    .supplyAsync(() -> script.execute(safeParams))
                    .get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
            Map<String, String> limited = limit(result);
            AUDIT_LOG.info("取数脚本调用成功 script={} params={} outputFields={} costMs={}",
                    scriptCode, safeParams.keySet(), limited.size(), System.currentTimeMillis() - startTime);
            return limited;
        } catch (TimeoutException ex) {
            AUDIT_LOG.warn("取数脚本调用超时 script={} params={} costMs={}",
                    scriptCode, safeParams.keySet(), System.currentTimeMillis() - startTime);
            throw new BizException(ErrorCode.DOC_SCRIPT_TIMEOUT, scriptCode);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BizException(ErrorCode.DOC_SCRIPT_TIMEOUT, scriptCode);
        } catch (ExecutionException ex) {
            AUDIT_LOG.warn("取数脚本调用失败 script={} params={} reason={}",
                    scriptCode, safeParams.keySet(), ex.getMessage());
            Throwable cause = ex.getCause();
            if (cause instanceof BizException bizException) {
                throw bizException;
            }
            throw new BizException(ErrorCode.SYSTEM_ERROR, "取数脚本执行失败：" + scriptCode);
        }
    }

    /**
     * 白名单表校验：脚本声明的表必须全部在允许范围内（R-029）。
     */
    private void assertWhitelistedTables(DocDataScript script) {
        List<String> tables = script.getWhitelistedTables();
        if (tables == null || tables.isEmpty()) {
            throw new BizException(ErrorCode.DOC_SCRIPT_SQL_FORBIDDEN, script.getCode());
        }
        for (String table : tables) {
            if (!ALLOWED_TABLES.contains(table)) {
                throw new BizException(ErrorCode.DOC_SCRIPT_SQL_FORBIDDEN,
                        "脚本[" + script.getCode() + "]访问非白名单表：" + table);
            }
        }
    }

    /**
     * 参数校验：只接受脚本声明的参数编码，取值不允许携带 SQL 片段（R-030）。
     */
    private Map<String, String> validateParams(DocDataScript script, Map<String, String> params) {
        Map<String, String> source = params == null ? Map.of() : params;
        List<String> declared = script.getParamCodes();
        for (String key : source.keySet()) {
            if (declared == null || !declared.contains(key)) {
                throw new BizException(ErrorCode.DOC_SCRIPT_PARAM_INVALID, "未声明的参数：" + key);
            }
        }
        Map<String, String> safe = new LinkedHashMap<>();
        if (declared != null) {
            for (String code : declared) {
                String value = source.get(code);
                if (value == null || value.isBlank()) {
                    throw new BizException(ErrorCode.DOC_SCRIPT_PARAM_INVALID, "缺少参数：" + code);
                }
                if (!SAFE_VALUE.matcher(value).matches() || SQL_FRAGMENT.matcher(value).matches()) {
                    throw new BizException(ErrorCode.DOC_SCRIPT_SQL_FORBIDDEN, "参数[" + code + "]取值非法");
                }
                safe.put(code, value);
            }
        }
        return safe;
    }

    /**
     * 输出行数上限：超出部分截断，避免脚本返回无限结果（R-029）。
     */
    private Map<String, String> limit(Map<String, String> result) {
        if (result == null || result.isEmpty()) {
            return Map.of();
        }
        if (result.size() <= MAX_OUTPUT_FIELDS) {
            return result;
        }
        Map<String, String> limited = new LinkedHashMap<>();
        int count = 0;
        for (Map.Entry<String, String> entry : result.entrySet()) {
            if (count++ >= MAX_OUTPUT_FIELDS) {
                break;
            }
            limited.put(entry.getKey(), entry.getValue());
        }
        return limited;
    }
}
