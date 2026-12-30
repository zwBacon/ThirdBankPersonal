package com.target.ydbank.product.support.script;

import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.ProductFieldSupport;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 内置脚本：产品发行要素取数。
 * <p>
 * 按产品 ID 参数绑定读取 {@code prd_product} 与 {@code prd_product_ext}，
 * 输出字段由产品快照的字段定义动态决定（R-029、R-030）。
 */
@Component
public class ProductIssueElementScript implements DocDataScript {

    /** 脚本编码 */
    public static final String SCRIPT_CODE = "PRODUCT_ISSUE_ELEMENTS";

    /** 产品 ID 参数 */
    public static final String PARAM_PRODUCT_ID = "productId";

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    public ProductIssueElementScript(PrdProductMapper prdProductMapper, PrdProductExtMapper prdProductExtMapper) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
    }

    @Override
    public String getCode() {
        return SCRIPT_CODE;
    }

    @Override
    public String getName() {
        return "产品发行要素";
    }

    @Override
    public String getDescription() {
        return "按产品 ID 取基础要素与已保存的发行阶段字段值，输出字段随产品字段定义动态变化";
    }

    @Override
    public List<String> getParamCodes() {
        return List.of(PARAM_PRODUCT_ID);
    }

    @Override
    public List<String> getOutputFields() {
        // 输出随产品字段定义动态生成，无固定清单
        return List.of();
    }

    @Override
    public List<String> getWhitelistedTables() {
        return List.of("prd_product", "prd_product_ext");
    }

    @Override
    public Map<String, String> execute(Map<String, String> params) {
        Long productId = Long.valueOf(params.get(PARAM_PRODUCT_ID));
        PrdProduct product = prdProductMapper.selectById(productId);
        if (product == null) {
            return Map.of();
        }
        Map<String, String> values = new LinkedHashMap<>(ProductFieldSupport.collectBaseValues(product));
        for (PrdProductExt ext : prdProductExtMapper.selectByProduct(productId)) {
            if (ext.getFieldValue() != null) {
                values.put(ext.getFieldCode(), ext.getFieldValue());
            }
        }
        return values;
    }
}
