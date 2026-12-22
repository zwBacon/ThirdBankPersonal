package com.target.ufs.product.service.product;

import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.featureconfig.SchemaRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 产品信息补充页读写服务（M1~M7）。
 *
 * <p>字段白名单来自 {@link SchemaRegistry#infoFieldKeysByProductType(String)}，
 * 落库表 {@code aurum_product_info}（product_id 唯一）。</p>
 */
@Service
@RequiredArgsConstructor
public class ProductInfoService {

    private static final String TABLE = "aurum_product_info";

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private final AurumProductService productService;

    /**
     * 查询产品信息补充内容 + 新建页上下文（只读，用于显隐条件判断）。
     */
    public Map<String, Object> getInfo(Long productId) {
        AurumProduct product = productService.getProductDetail(productId);
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(
                    "SELECT * FROM " + TABLE + " WHERE product_id = ?", productId);
            row.forEach((k, v) -> {
                if (!"product_id".equalsIgnoreCase(k)) {
                    result.put(snakeToCamel(k), v);
                }
            });
        } catch (EmptyResultDataAccessException ignored) {
            // 尚未补充过，返回空
        }

        // 新建页上下文（只读，不参与保存）
        putIfNotNull(result, "productCode", product.getProductCode());
        putIfNotNull(result, "productName", product.getProductName());
        putIfNotNull(result, "productShortName", product.getProductShortName());
        putIfNotNull(result, "productType", product.getProductType());
        putIfNotNull(result, "currencyCode", product.getCurrencyCode());
        putIfNotNull(result, "riskLevel", product.getRiskLevel());
        putIfNotNull(result, "raiseStartDate", product.getRaiseStartDate());
        putIfNotNull(result, "valueDate", product.getValueDate());
        putIfNotNull(result, "minAmount", product.getMinAmount());
        putIfNotNull(result, "maxAmount", product.getMaxAmount());
        putIfNotNull(result, "floatMethod", product.getFloatMethod());
        putIfNotNull(result, "canTransfer", product.getCanTransfer());
        putIfNotNull(result, "hasKnockOut", product.getHasKnockOut());
        putIfNotNull(result, "tieredInterest", product.getTieredInterest());
        putIfNotNull(result, "allowOverdraft", product.getAllowOverdraft());
        putIfNotNull(result, "autoTransferNotice", product.getAutoTransferNotice());
        return result;
    }

    /**
     * 保存（UPSERT）产品信息补充内容。
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveInfo(Long productId, Map<String, Object> body) {
        AurumProduct product = productService.getProductDetail(productId);
        Set<String> whitelist = SchemaRegistry.infoFieldKeysByProductType(product.getProductType());

        Map<String, Object> data = new LinkedHashMap<>();
        if (body != null) {
            for (Map.Entry<String, Object> e : body.entrySet()) {
                if (whitelist.contains(e.getKey())) {
                    data.put(e.getKey(), normalize(e.getValue()));
                }
            }
        }
        if (data.isEmpty()) {
            return;
        }

        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<String> updates = new ArrayList<>();
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("productId", productId);

        for (Map.Entry<String, Object> e : data.entrySet()) {
            String column = camelToSnake(e.getKey());
            String param = "p_" + column;
            columns.add(column);
            placeholders.add(":" + param);
            updates.add(column + " = EXCLUDED." + column);
            params.addValue(param, e.getValue());
        }

        String sql = "INSERT INTO " + TABLE + " (product_id, " + String.join(", ", columns) + ") VALUES "
                + "(:productId, " + String.join(", ", placeholders) + ") "
                + "ON CONFLICT (product_id) DO UPDATE SET " + String.join(", ", updates);
        namedParameterJdbcTemplate.update(sql, params);
    }

    private static Object normalize(Object v) {
        if (v instanceof String s) {
            return StringUtils.hasText(s) ? s.trim() : null;
        }
        if (v instanceof List<?> list) {
            return list.stream()
                    .filter(x -> x != null && StringUtils.hasText(String.valueOf(x)))
                    .map(String::valueOf)
                    .reduce((a, b) -> a + "," + b)
                    .orElse(null);
        }
        return v;
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.putIfAbsent(key, value);
        }
    }

    private static String camelToSnake(String camel) {
        return camel.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    private static String snakeToCamel(String snake) {
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : snake.toLowerCase().toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
    }
}
