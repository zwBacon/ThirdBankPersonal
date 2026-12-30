package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 取数脚本注册表：模板配置只能选择已注册脚本（《产品中心》11.6）。
 */
@Component
public class DocScriptRegistry {

    private final Map<String, DocDataScript> scripts = new LinkedHashMap<>();

    public DocScriptRegistry(List<DocDataScript> scripts) {
        for (DocDataScript script : scripts) {
            DocDataScript existing = this.scripts.putIfAbsent(script.getCode(), script);
            if (existing != null) {
                throw new IllegalStateException("取数脚本编码重复：" + script.getCode());
            }
        }
    }

    /**
     * 已注册脚本清单，按编码排序。
     */
    public List<DocDataScript> list() {
        return new ArrayList<>(scripts.values());
    }

    /**
     * 按编码取脚本，未注册即拒绝，避免动态执行未知脚本（R-030）。
     */
    public DocDataScript require(String scriptCode) {
        DocDataScript script = scriptCode == null ? null : scripts.get(scriptCode);
        if (script == null) {
            throw new BizException(ErrorCode.DOC_SCRIPT_NOT_FOUND, String.valueOf(scriptCode));
        }
        return script;
    }

    /**
     * 脚本是否已注册。
     */
    public boolean exists(String scriptCode) {
        return scriptCode != null && scripts.containsKey(scriptCode);
    }
}
