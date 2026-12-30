package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品文件分页查询条件。
 */
@Data
public class ProductFileQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    @NotNull(message = "产品 ID 不能为空")
    private Long productId;

    /** 文件类型：APPROVAL-审批单 / ATTACHMENT-产品附件 */
    @Pattern(regexp = "APPROVAL|ATTACHMENT", message = "文件类型只能为 APPROVAL 或 ATTACHMENT")
    private String fileType;

    /** 文件业务编码，传入即查询该文件全部历史版本 */
    private String fileCode;

    /** 版本状态：ENABLED-当前版本 / HISTORY-历史版本 */
    @Pattern(regexp = "ENABLED|HISTORY", message = "版本状态只能为 ENABLED 或 HISTORY")
    private String status;

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码不能小于 1")
    private Long pageNum = 1L;

    /** 每页条数 */
    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Long pageSize = 20L;
}
