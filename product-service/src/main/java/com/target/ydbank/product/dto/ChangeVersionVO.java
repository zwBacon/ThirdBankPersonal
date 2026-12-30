package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 产品变更版本视图。
 */
@Data
public class ChangeVersionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本 ID */
    private Long id;

    /** 产品 ID */
    private Long productId;

    /** 产品代码 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 版本号 */
    private Integer versionNo;

    /** 变更类型 */
    private String changeType;

    /** 变更原因 */
    private String changeReason;

    /** 变更状态 */
    private String changeStatus;

    /** 变更生效日期 */
    private LocalDate effectiveDate;

    /** 关联审批实例 ID */
    private Long instanceId;

    /** 审批实例编号 */
    private String instanceNo;

    /** 审批实例状态 */
    private String approvalStatus;

    /** 创建人 */
    private Long createBy;

    /** 创建时间 */
    private LocalDateTime createTime;
}
