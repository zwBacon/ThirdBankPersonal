package com.target.ydbank.product.support;

import java.util.List;
import java.util.Map;

/**
 * 内置取数脚本：以代码实现，可由开发者重写扩展（《产品中心》11.6）。
 * <p>
 * 依据 R-029：脚本仅执行 SELECT、访问白名单表、使用参数绑定，并受行数与超时上限约束；
 * 依据 R-030：脚本不接受自由输入 SQL，参数取值经 {@link DocScriptExecutor} 白名单校验。
 */
public interface DocDataScript {

    /**
     * 脚本编码，模板配置只能选择已注册脚本。
     */
    String getCode();

    /**
     * 脚本名称。
     */
    String getName();

    /**
     * 脚本说明。
     */
    String getDescription();

    /**
     * 允许传入的参数编码，未声明的参数一律拒绝。
     */
    List<String> getParamCodes();

    /**
     * 输出字段清单；按产品字段定义动态取数的脚本返回空清单。
     */
    List<String> getOutputFields();

    /**
     * 解析脚本可提供的结果字段，供页面建立「结果字段 → 占位符」映射；
     * 输出随产品类型字段定义动态变化的脚本重写本方法。
     *
     * @param prodTypeId 模板所属产品类型，可空
     */
    default List<String> resolveOutputFields(Long prodTypeId) {
        return getOutputFields();
    }

    /**
     * 访问的数据表白名单，须全部落在 {@link DocScriptExecutor} 允许的范围内。
     */
    List<String> getWhitelistedTables();

    /**
     * 执行取数，返回「字段编码 → 字段值」，禁止拼接 SQL。
     */
    Map<String, String> execute(Map<String, String> params);
}
