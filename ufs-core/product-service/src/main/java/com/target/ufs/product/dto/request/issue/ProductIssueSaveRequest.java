package com.target.ufs.product.dto.request.issue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ProductIssueSaveRequest {

    @NotBlank(message = "发行批次编码不能为空")
    private String issueCode;

    @NotBlank(message = "发行批次名称不能为空")
    private String issueName;

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    private String issueMode;
    private String targetType;

    @NotBlank(message = "发行金额不能为空")
    private String issueAmount;

    @NotBlank(message = "发行利率不能为空")
    private String rate;

    @NotBlank(message = "募集开始日期不能为空")
    private String raiseStartDate;

    @NotBlank(message = "募集结束日期不能为空")
    private String raiseEndDate;

    private String maturityDate;
    private List<String> channelCodes;
}