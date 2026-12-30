package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 产品台账分页与查询条件。
 * <p>
 * 依据《产品中心》11.3：产品名称、产品代码、产品类型、状态、所属目录、创建人、创建日期区间。
 */
@Data
public class ProductQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品名称，模糊匹配 */
    @Size(max = 128, message = "产品名称长度不能超过 128")
    private String prodName;

    /** 产品代码，模糊匹配 */
    @Size(max = 64, message = "产品代码长度不能超过 64")
    private String prodCode;

    /** 产品类型 ID */
    private Long prodTypeId;

    /** 产品状态 */
    @Pattern(regexp = "DRAFT|DECLARE_PENDING|DECLARE_APPROVED|ISSUE_FILLING|ISSUE_PENDING|ISSUE_APPROVED"
            + "|ON_SHELF|OFF_SHELF|EXPIRED|CHANGING|PENDING_APPROVAL", message = "产品状态不合法")
    private String prodStatus;

    /** 所属目录 ID */
    private Long catalogId;

    /** 创建人 userId */
    private Long createBy;

    /** 创建日期起 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate createDateFrom;

    /** 创建日期止 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate createDateTo;

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码不能小于 1")
    private Long pageNum = 1L;

    /** 每页条数 */
    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Long pageSize = 20L;
}
