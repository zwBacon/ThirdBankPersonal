package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品附件类型视图对象。
 */
@Data
public class AttachTypeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件类型 ID */
    private Long id;

    /** 所属产品类型 ID */
    private Long prodTypeId;

    /** 附件编码 */
    private String attachCode;

    /** 附件名称 */
    private String attachName;

    /** 是否必需：1-必需 / 0-可选 */
    private Integer requiredFlag;

    /** 是否可生成：1-可生成 / 0-仅可上传 */
    private Integer generableFlag;

    /** 绑定的文档模板 ID */
    private Long docTemplateId;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
