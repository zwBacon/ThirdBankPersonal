package com.target.ufs.product.entity.config;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 字段规则配置（aurum_field_rule_config，324 行 = 6 类 × 54/52/56/56/53/53）。
 *
 * <p>规则以 JSON 列存储，求值在服务层完成；本实体只做映射。</p>
 */
@Data
@TableName("aurum_field_rule_config")
public class FieldRuleConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 产品类型（6 类） */
    private String productType;
    /** 字段码 */
    private String fieldCode;
    /** 字段类型：STRING / NUMBER / DECIMAL / DATE / ENUM / BOOLEAN / OBJECT / ARRAY */
    private String fieldType;
    /** 可见规则 JSON */
    private String visibleRuleJson;
    /** 必填规则 JSON */
    private String requiredRuleJson;
    /** 只读规则 JSON */
    private String readonlyRuleJson;
    /** 校验规则 JSON */
    private String validateRuleJson;
    /** 字段级权限规则 JSON */
    private String permissionRuleJson;
    /** 扩展 JSON：fieldName/step/isCommon/defaultValue/defaultSource/dictType/errorCode/errorMessage/order/crossRules */
    private String extJson;
    /** ENABLED / DISABLED */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
