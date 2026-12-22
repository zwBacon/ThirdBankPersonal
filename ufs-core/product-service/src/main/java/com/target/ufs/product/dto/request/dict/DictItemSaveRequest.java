package com.target.ufs.product.dto.request.dict;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictItemSaveRequest {
    @NotBlank(message = "字典类型不能为空")
    private String typeCode;
    @NotBlank(message = "字典项编码不能为空")
    private String itemCode;
    private String itemLabel;
    private String itemValue;
    private String itemExtra;
    private String sortOrder;
    private String enabledFlag;
}