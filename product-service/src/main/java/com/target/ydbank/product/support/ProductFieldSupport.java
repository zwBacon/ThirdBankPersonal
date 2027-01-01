package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.ProductFieldValueDTO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldDataType;
import com.target.ydbank.product.enums.TermUnit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 产品要素支撑：字段编码与产品主表列的双向映射、类型校验与必填校验。
 * <p>
 * 依据《产品中心》11.4：申报字段由产品类型字段定义驱动，其中基础信息中的产品名称、
 * 产品类型、所属目录、币种与金额利率类要素同时冗余到 {@code prd_product} 主表，便于台账查询与导出；
 * 产品代码由系统生成后只读（R-023），不再由请求字段回写；必填校验仅在产品提交审批时执行。
 */
public final class ProductFieldSupport {

    /** 产品名称字段编码 */
    public static final String FIELD_PROD_NAME = "prodName";

    /** 产品代码字段编码 */
    public static final String FIELD_PROD_CODE = "prodCode";

    /** 产品类型字段编码 */
    public static final String FIELD_PROD_TYPE_CODE = "prodTypeCode";

    /** 所属目录字段编码 */
    public static final String FIELD_CATALOG_ID = "catalogId";

    /** 币种字段编码 */
    public static final String FIELD_CURRENCY = "currency";

    /** 起存金额字段编码 */
    public static final String FIELD_MIN_AMOUNT = "minAmount";

    /** 执行利率字段编码 */
    public static final String FIELD_EXEC_RATE = "execRate";

    /** 存期字段编码 */
    public static final String FIELD_TERM_VALUE = "termValue";

    /** 期限单位字段编码 */
    public static final String FIELD_TERM_UNIT = "termUnit";

    /** 发行起始日字段编码 */
    public static final String FIELD_SALE_START_DATE = "saleStartDate";

    /** 发行结束日字段编码 */
    public static final String FIELD_SALE_END_DATE = "saleEndDate";

    /** 备注字段编码 */
    public static final String FIELD_REMARK = "remark";

    private ProductFieldSupport() {
    }

    /**
     * 请求字段清单转字段编码到值的映射，忽略空编码，值统一去除首尾空白。
     */
    public static Map<String, String> toValueMap(List<ProductFieldValueDTO> fields) {
        Map<String, String> values = new LinkedHashMap<>();
        if (fields == null) {
            return values;
        }
        for (ProductFieldValueDTO field : fields) {
            if (field == null || field.getFieldCode() == null || field.getFieldCode().isBlank()) {
                continue;
            }
            values.put(field.getFieldCode().trim(), normalize(field.getFieldValue()));
        }
        return values;
    }

    /**
     * 规范化字段值。
     */
    public static String normalize(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 字段定义按字段编码建索引。
     */
    public static Map<String, PrdFieldDef> indexByCode(List<PrdFieldDef> defs) {
        Map<String, PrdFieldDef> index = new LinkedHashMap<>();
        if (defs == null) {
            return index;
        }
        for (PrdFieldDef def : defs) {
            index.put(def.getFieldCode(), def);
        }
        return index;
    }

    /**
     * 校验请求字段均存在于产品快照的字段定义范围内（R-024）。
     */
    public static void assertInSnapshot(Map<String, PrdFieldDef> defs, Map<String, String> values) {
        for (String fieldCode : values.keySet()) {
            if (!defs.containsKey(fieldCode)) {
                throw new BizException(ErrorCode.PRODUCT_FIELD_NOT_IN_SNAPSHOT, fieldCode);
            }
        }
    }

    /**
     * 按字段定义类型校验取值，非法值即拒绝（金额利率禁止浮点运算，统一按 BigDecimal 解析）。
     */
    public static void validateValues(Map<String, PrdFieldDef> defs, Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            PrdFieldDef def = defs.get(entry.getKey());
            String value = entry.getValue();
            if (def == null || value == null || value.isBlank()) {
                continue;
            }
            FieldDataType dataType = FieldDataType.parse(def.getDataType());
            if (dataType == null) {
                continue;
            }
            switch (dataType) {
                case NUMBER, AMOUNT, RATE -> parseDecimal(def, value);
                case DATE -> parseDate(def, value);
                case BOOLEAN -> assertBoolean(def, value);
                default -> {
                    // 字符串与字典取值由长度与字典来源约束，此处不额外校验
                }
            }
        }
    }

    /**
     * 必填校验：仅提交审批时执行，缺失字段一次性汇总返回。
     */
    public static void assertRequired(List<PrdFieldDef> defs, Map<String, String> values) {
        List<String> missing = new ArrayList<>();
        for (PrdFieldDef def : defs) {
            if (!Integer.valueOf(1).equals(def.getRequiredFlag())
                    || !EnableStatus.ENABLED.name().equals(def.getStatus())) {
                continue;
            }
            String value = values.get(def.getFieldCode());
            if (value == null || value.isBlank()) {
                missing.add(def.getFieldName());
            }
        }
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_REQUIRED, String.join("、", missing));
        }
    }

    /**
     * 请求值合并到产品主表冗余列：仅覆盖请求中出现的字段。
     * <p>
     * 产品代码由系统生成且不可修改（R-023），故不由请求字段值回写。
     */
    public static void applyBaseValues(PrdProduct product, Map<String, String> values) {
        applyText(values, FIELD_PROD_NAME, product::setProdName);
        applyText(values, FIELD_CURRENCY, product::setCurrency);
        applyText(values, FIELD_REMARK, product::setRemark);
        String catalogId = text(values, FIELD_CATALOG_ID);
        if (catalogId != null) {
            product.setCatalogId(parseLong(FIELD_CATALOG_ID, catalogId));
        }
        String minAmount = text(values, FIELD_MIN_AMOUNT);
        if (minAmount != null) {
            product.setMinAmount(new BigDecimal(minAmount));
        }
        String execRate = text(values, FIELD_EXEC_RATE);
        if (execRate != null) {
            product.setExecRate(new BigDecimal(execRate));
        }
        String termValue = text(values, FIELD_TERM_VALUE);
        if (termValue != null) {
            product.setTermValue(parseInteger(FIELD_TERM_VALUE, termValue));
        }
        String termUnit = text(values, FIELD_TERM_UNIT);
        if (termUnit != null) {
            TermUnit unit = TermUnit.parse(termUnit);
            if (unit == null) {
                throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, FIELD_TERM_UNIT);
            }
            product.setTermUnit(unit.name());
        }
        String saleStartDate = text(values, FIELD_SALE_START_DATE);
        if (saleStartDate != null) {
            product.setSaleStartDate(LocalDate.parse(saleStartDate));
        }
        String saleEndDate = text(values, FIELD_SALE_END_DATE);
        if (saleEndDate != null) {
            product.setSaleEndDate(LocalDate.parse(saleEndDate));
        }
    }

    /**
     * 汇总产品主表冗余列的字段取值，用于必填校验与详情回显。
     */
    public static Map<String, String> collectBaseValues(PrdProduct product) {
        Map<String, String> values = new LinkedHashMap<>();
        putIfPresent(values, FIELD_PROD_NAME, product.getProdName());
        putIfPresent(values, FIELD_PROD_CODE, product.getProdCode());
        putIfPresent(values, FIELD_PROD_TYPE_CODE, product.getProdTypeCode());
        putIfPresent(values, FIELD_CATALOG_ID, product.getCatalogId());
        putIfPresent(values, FIELD_CURRENCY, product.getCurrency());
        putIfPresent(values, FIELD_MIN_AMOUNT, product.getMinAmount());
        putIfPresent(values, FIELD_EXEC_RATE, product.getExecRate());
        putIfPresent(values, FIELD_TERM_VALUE, product.getTermValue());
        putIfPresent(values, FIELD_TERM_UNIT, product.getTermUnit());
        putIfPresent(values, FIELD_SALE_START_DATE, product.getSaleStartDate());
        putIfPresent(values, FIELD_SALE_END_DATE, product.getSaleEndDate());
        putIfPresent(values, FIELD_REMARK, product.getRemark());
        return values;
    }

    private static String text(Map<String, String> values, String fieldCode) {
        String value = values.get(fieldCode);
        return value == null || value.isBlank() ? null : value;
    }

    private static void applyText(Map<String, String> values, String fieldCode,
                                  java.util.function.Consumer<String> setter) {
        String value = text(values, fieldCode);
        if (value != null) {
            setter.accept(value);
        }
    }

    private static BigDecimal parseDecimal(PrdFieldDef def, String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, def.getFieldName());
        }
    }

    private static LocalDate parseDate(PrdFieldDef def, String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, def.getFieldName());
        }
    }

    private static void assertBoolean(PrdFieldDef def, String value) {
        Set<String> allowed = new LinkedHashSet<>(List.of("1", "0", "true", "false"));
        if (!allowed.contains(value.toLowerCase(java.util.Locale.ROOT))) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, def.getFieldName());
        }
    }

    private static Long parseLong(String fieldCode, String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, fieldCode);
        }
    }

    private static Integer parseInteger(String fieldCode, String value) {
        try {
            return new BigDecimal(value).intValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new BizException(ErrorCode.PRODUCT_FIELD_VALUE_INVALID, fieldCode);
        }
    }

    private static void putIfPresent(Map<String, String> values, String fieldCode, Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof BigDecimal decimal) {
            values.put(fieldCode, decimal.toPlainString());
        } else {
            values.put(fieldCode, String.valueOf(value));
        }
    }
}
