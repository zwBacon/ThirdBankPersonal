package com.target.ufs.product.dto.request.template;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TemplateSaveRequest {
    @NotBlank(message = "模板编码不能为空")
    private String templateCode;
    @NotBlank(message = "模板名称不能为空")
    private String templateName;
    private String productType;
    private String description;
    private String tags;
    private String templateConfig;
}