package com.target.ufs.product.controller.faq;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.faq.FaqSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.faq.AurumProductFaq;
import com.target.ufs.product.service.faq.ProductFaqService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/product-faqs")
@RequiredArgsConstructor
public class ProductFaqController {

    private final ProductFaqService productFaqService;
    private final UserContext userContext;

    @GetMapping("/{productId}")
    public Result<List<AurumProductFaq>> listByProduct(@PathVariable Long productId) {
        return Result.ok(productFaqService.listByProduct(productId));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody FaqSaveRequest request) {
        return Result.ok(IdVO.of(productFaqService.addOne(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody FaqSaveRequest request) {
        productFaqService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productFaqService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
