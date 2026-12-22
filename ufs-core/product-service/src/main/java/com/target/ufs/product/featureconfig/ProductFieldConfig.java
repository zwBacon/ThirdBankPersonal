package com.target.ufs.product.featureconfig;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ProductFieldConfig {

    private String key;
    private String label;
    private String type;
    private String group;
    private Integer span;
    private String dictCode;
    private String placeholder;
    private String help;
    private String suffix;
    private Object defaultValue;
    private Boolean required;
    private List<FieldRule> rules;
    private Integer order;
    private String phase;

    private Integer precision;
    private String unit;
    private Boolean readOnlyOnUpdate;
    private Boolean sensitive;
    private String maskType;
    private Boolean requiresApproval;
    private Boolean auditLog;
    private Map<String, String> dictCascade;
    private List<ConditionalDict> conditionalDict;
    private String permissionCode;
    private Boolean emptyAsNull;
    private String fieldGroup;
    private List<String> visibleOnMode;

    private ConditionGroup visibleWhen;
    private ConditionGroup requiredWhen;
    private ConditionGroup disabledWhen;

    private List<ProductFieldConfig> items;
    private Integer minItems;
    private Integer maxItems;
    private String rowKey;

    private String accept;
    private Integer maxSizeMB;
    private Boolean multiple;
    private Boolean previewable;

    private String format;

    private String onHideValue;

    private List<String> applicableProductTypes;

    private Boolean readOnly;
    private ConditionGroup editableWhen;

    public ProductFieldConfig showWhen(ConditionGroup g) {
        this.visibleWhen = g;
        return this;
    }

    public ProductFieldConfig disableWhen(ConditionGroup g) {
        this.disabledWhen = g;
        return this;
    }

    public ProductFieldConfig requireWhen(ConditionGroup g) {
        this.requiredWhen = g;
        return this;
    }

    public ProductFieldConfig editWhen(ConditionGroup g) {
        this.editableWhen = g;
        return this;
    }

    public ProductFieldConfig readOnly() {
        this.readOnly = true;
        return this;
    }

    public ProductFieldConfig readOnlyOnUpdate() {
        this.readOnlyOnUpdate = true;
        return this;
    }

    public ProductFieldConfig fieldGroup(String g) {
        this.fieldGroup = g;
        return this;
    }

    public ProductFieldConfig onlyFor(String... types) {
        this.applicableProductTypes = List.of(types);
        return this;
    }
}
