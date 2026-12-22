
package com.target.ufs.product.dto.request.faq;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FaqSaveRequest {
    private Long id;
    @NotNull(message = "产品ID不能为空")
    private Long productId;
    @NotBlank(message = "问题不能为空")
    private String question;
    private String answer;
    private String sortOrder;
}