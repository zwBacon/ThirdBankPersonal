package com.target.ydbank.config.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典项，对应 plt_dict_item：value 创建后不可修改，字典项不可删除仅可停用（R-020）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_dict_item")
public class PltDictItem extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 所属字典类型 ID */
    private Long dictTypeId;

    /** 字典项编码 */
    private String itemCode;

    /** 字典值，创建后不可修改 */
    private String itemValue;

    /** 字典项显示名 */
    private String itemLabel;

    /** 排序号 */
    private Integer sortNo;

    /** 启用标记：1-启用 / 0-停用 */
    private Integer enabledFlag;

    /** 备注 */
    private String remark;
}
