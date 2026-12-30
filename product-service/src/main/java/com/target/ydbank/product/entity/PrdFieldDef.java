package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品字段定义，对应 prd_field_def：按产品类型与版本维护，字段集合驱动申报与发行表单。
 * <p>
 * 依据《产品中心》11.2、《附录 C》R-024：同一产品类型的每一版字段定义整体留存且不可修改，
 * 变更以「复制当前版本 + 应用变更」的方式生成新版本；产品创建时快照版本号，
 * 因此字段定义的后续变更不影响已创建产品。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_field_def")
public class PrdFieldDef extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    private Long prodTypeId;

    /** 字段定义版本号 */
    private Integer defVersion;

    /** 字段编码，同类型同版本内唯一 */
    private String fieldCode;

    /** 字段名称 */
    private String fieldName;

    /** 数据类型：STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT */
    private String dataType;

    /** 所属阶段：DECLARE-申报 / ISSUE-发行 */
    private String stage;

    /** 所属分组，对应表单分组标题 */
    private String groupName;

    /** 是否必填：1-必填 / 0-非必填 */
    private Integer requiredFlag;

    /** 校验规则，如长度、范围、正则 */
    private String validateRule;

    /** 字典来源编码，data_type 为 DICT 时使用 */
    private String dictTypeCode;

    /** 联动规则，JSON 或表达式 */
    private String linkRule;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
