package com.target.ydbank.product.support.script;

import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.ProductFieldSupport;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 内置脚本：产品基础信息取数。
 * <p>
 * 仅按产品 ID 参数绑定查询 {@code prd_product}（R-029、R-030）。
 */
@Component
public class ProductBaseInfoScript implements DocDataScript {

    /** 脚本编码 */
    public static final String SCRIPT_CODE = "PRODUCT_BASE_INFO";

    /** 产品 ID 参数 */
    public static final String PARAM_PRODUCT_ID = "productId";

    private final PrdProductMapper prdProductMapper;

    public ProductBaseInfoScript(PrdProductMapper prdProductMapper) {
        this.prdProductMapper = prdProductMapper;
    }

    @Override
    public String getCode() {
        return SCRIPT_CODE;
    }

    @Override
    public String getName() {
        return "产品基础信息";
    }

    @Override
    public String getDescription() {
        return "按产品 ID 取产品代码、名称、类型、状态与起息到期等基础要素";
    }

    @Override
    public List<String> getParamCodes() {
        return List.of(PARAM_PRODUCT_ID);
    }

    @Override
    public List<String> getOutputFields() {
        // 与 ProductFieldSupport.collectBaseValues 的输出键保持一致，避免映射到脚本不返回的字段
        return List.of("prodCode", "prodName", "prodTypeCode", "catalogId", "currency", "minAmount",
                "execRate", "termValue", "termUnit", "saleStartDate", "saleEndDate", "remark");
    }

    @Override
    public List<String> getWhitelistedTables() {
        return List.of("prd_product");
    }

    @Override
    public Map<String, String> execute(Map<String, String> params) {
        PrdProduct product = prdProductMapper.selectById(Long.valueOf(params.get(PARAM_PRODUCT_ID)));
        return product == null ? Map.of() : ProductFieldSupport.collectBaseValues(product);
    }
}
