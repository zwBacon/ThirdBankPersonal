package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档模板占位符，对应 prd_doc_placeholder：上传模板后扫描 ${} 生成清单，
 * 并与取数脚本输出字段建立映射（《产品中心》11.6）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_doc_placeholder")
public class PrdDocPlaceholder extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属文档模板 ID */
    private Long templateId;

    /** 占位符编码，模板内唯一 */
    private String placeholderCode;

    /** 占位符显示名称 */
    private String placeholderName;

    /** 取数来源：SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量 */
    private String sourceType;

    /** 映射的字段编码 */
    private String fieldCode;

    /** 默认值 */
    private String defaultValue;

    /** 是否已完成映射：1-已完成 / 0-未完成 */
    private Integer mappedFlag;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    private String remark;
}
