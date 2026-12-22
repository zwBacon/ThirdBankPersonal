package com.target.ufs.product.controller.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.template.TemplateInstantiateRequest;
import com.target.ufs.product.dto.request.template.TemplateSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.template.AurumProductTemplate;
import com.target.ufs.product.service.template.ProductTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/templates")
@RequiredArgsConstructor
public class ProductTemplateController {

    private final ProductTemplateService templateService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductTemplate>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String deleteFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(templateService.pageTemplates(pageNum, pageSize, keyword, productType, status,deleteFlag));
    }

    @GetMapping("/{id}")
    public Result<AurumProductTemplate> detail(@PathVariable Long id) {
        return Result.ok(templateService.detail(id));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody TemplateSaveRequest request) {
        return Result.ok(IdVO.of(templateService.create(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody TemplateSaveRequest request) {
        templateService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        templateService.delete(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/instantiate")
    public Result<IdVO> instantiate(@PathVariable Long id, @Valid @RequestBody TemplateInstantiateRequest request) {
        return Result.ok(IdVO.of(templateService.instantiate(id, request, userContext.getOperatorId())));
    }
}
