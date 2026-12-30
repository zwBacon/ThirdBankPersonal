package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品附件类型，对应 prd_attach_type：按产品类型配置附件清单。
 * <p>
 * 依据《产品中心》11.2：附件类型配置附件编码、名称、是否必需、是否可生成、排序；
 * 理财类产品的九大附件为该配置的一个实例。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_attach_type")
public class PrdAttachType extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    private Long prodTypeId;

    /** 附件编码，同类型内唯一 */
    private String attachCode;

    /** 附件名称 */
    private String attachName;

    /** 是否必需：1-必需 / 0-可选 */
    private Integer requiredFlag;

    /** 是否可生成：1-可生成 / 0-仅可上传 */
    private Integer generableFlag;

    /** 绑定的文档模板 ID，可生成附件使用 */
    private Long docTemplateId;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
