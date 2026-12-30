package com.target.ydbank.config.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 参数，对应 plt_param：module_code + param_key 唯一，参数键不可改、值可改，变更留审计。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_param")
public class PltParam extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 参数键，模块内唯一且不可修改 */
    private String paramKey;

    /** 参数名称 */
    private String paramName;

    /** 参数值 */
    private String paramValue;

    /** 默认值 */
    private String defaultValue;

    /** 参数类型：TEXT/BOOLEAN/NUMBER/DATE 等 */
    private String paramType;

    /** 可选值清单 */
    private String valueOptions;

    /** 是否可修改：1-可修改 / 0-只读 */
    private Integer editableFlag;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
