package com.target.ufs.product.dto.request.change;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ChangeSaveRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotBlank(message = "变更类型不能为空")
    private String changeType;

    private String changeLevel;
    private String changeField;
    private String reason;

    @NotEmpty(message = "变更项不能为空")
    private List<ChangeItem> items;

    private Impact impact;

    @Data
    public static class ChangeItem {
        private String fieldName;
        private String fieldLabel;
        private String oldValue;
        private String newValue;
        private String sortOrder;
    }

    @Data
    public static class Impact {
        private String affectedCustomers;
        private String affectedAmount;
        private String impactDesc;
        private String estimatedCompleteDate;
    }
}