package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/product-template-fields 响应（契约 §2.9）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TemplateFieldResp {

    private String productType;
    private String templateId;
    private String stage;
    private String templateConfig;
    private boolean editable;
    private String ruleVersion;
    private List<Group> groups;
    private List<Field> commonFields;
    private List<Field> featureFields;
    private List<Field> fields;
    private Summary summary;

    @Data
    public static class Group {
        private String key;
        private String label;
        private List<Field> fields;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Field {
        private String fieldCode;
        private String fieldName;
        private boolean common;
        private boolean required;
        private String dataType;
        private String dictType;
        private String defaultValueSource;
        private Object defaultValue;
        private String step;
        private Integer order;
        private String errorCode;
        private String errorMessage;
        private String dictCode;
    }

    @Data
    public static class Summary {
        private int commonCount;
        private int featureCount;
        private int total;
    }
}
