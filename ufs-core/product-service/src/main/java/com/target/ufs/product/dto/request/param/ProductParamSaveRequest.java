package com.target.ufs.product.dto.request.param;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class ProductParamSaveRequest {
    @NotNull(message = "产品ID不能为空")
    private Long productId;
    private List<ParamItem> params;

    @Data
    public static class ParamItem {
        private String paramGroup;
        private String paramKey;
        private String paramLabel;
        private String paramValue;
        private String paramType;
        private String sortOrder;
        private String requiredFlag;
    }
}