package com.target.ufs.product.controller.doc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.doc.DocTemplateSaveReq;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.doc.AurumDocTemplate;
import com.target.ufs.product.service.doc.DocTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 文档模板（BACKEND_V2 §4.3）。 */
@RestController
@RequestMapping("/doc-templates")
@RequiredArgsConstructor
public class DocTemplateController {

    private final DocTemplateService docTemplateService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumDocTemplate>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String docType,
            @RequestParam(required = false) String businessLine,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(docTemplateService.page(pageNum, pageSize, docType, businessLine, status, keyword));
    }

    @GetMapping("/types")
    public Result<List<AurumDictItem>> types() {
        return Result.ok(docTemplateService.docTypes());
    }

    @GetMapping("/applicable")
    public Result<List<AurumDocTemplate>> applicable(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) String businessLine) {
        return Result.ok(docTemplateService.applicable(productId, productType, businessLine));
    }

    @GetMapping("/{id}")
    public Result<AurumDocTemplate> detail(@PathVariable Long id) {
        return Result.ok(docTemplateService.detail(id));
    }

    @PostMapping
    public Result<Map<String, String>> create(@RequestBody DocTemplateSaveReq req) {
        Long id = docTemplateService.create(req, userContext.getOperatorId());
        return Result.ok(Map.of("id", String.valueOf(id)));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody DocTemplateSaveReq req) {
        docTemplateService.update(id, req, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        docTemplateService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/publish")
    public Result<Boolean> publish(@PathVariable Long id) {
        docTemplateService.publish(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/deprecate")
    public Result<Boolean> deprecate(@PathVariable Long id) {
        docTemplateService.deprecate(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }
}
