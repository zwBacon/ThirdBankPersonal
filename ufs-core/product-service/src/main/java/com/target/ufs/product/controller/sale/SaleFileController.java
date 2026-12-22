package com.target.ufs.product.controller.sale;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.sale.SaleFileUploadReq;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.service.sale.SaleFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 销售文件 1+9（BACKEND_V2 §4.3）。 */
@RestController
@RequestMapping("/sale-files")
@RequiredArgsConstructor
public class SaleFileController {

    private final SaleFileService saleFileService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumSaleFile>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String completenessFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(saleFileService.page(pageNum, pageSize, productId, fileType, source, completenessFlag));
    }

    @GetMapping("/product/{productId}")
    public Result<List<AurumSaleFile>> list(@PathVariable Long productId) {
        return Result.ok(saleFileService.listByProduct(productId));
    }

    @GetMapping("/{id}")
    public Result<AurumSaleFile> detail(@PathVariable Long id) {
        return Result.ok(saleFileService.get(id));
    }

    /** §4.4 约定为 POST，同时保留 GET 兼容既有调用 */
    @RequestMapping(value = "/product/{productId}/check-completeness",
            method = {RequestMethod.GET, RequestMethod.POST})
    public Result<SaleFileService.CompletenessResult> check(@PathVariable Long productId) {
        return Result.ok(saleFileService.checkCompleteness(productId));
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestBody SaleFileUploadReq req) {
        Long id = saleFileService.upload(req, userContext.getOperatorId());
        return Result.ok(Map.of("id", String.valueOf(id)));
    }

    @PostMapping("/generate")
    public Result<Map<String, String>> generate(@RequestBody Map<String, String> body) {
        Long productId = Long.valueOf(body.get("productId"));
        String docType = body.get("docType");
        Long templateId = body.get("templateId") == null ? null : Long.valueOf(body.get("templateId"));
        AurumSaleFile file = saleFileService.generate(productId, docType, templateId,
                userContext.getOperatorId());
        return Result.ok(Map.of(
                "fileId", String.valueOf(file.getId()),
                "fileName", file.getFileName() == null ? "" : file.getFileName(),
                "fileUrl", file.getFileUrl() == null ? "" : file.getFileUrl()));
    }

    @PostMapping("/{id}/regenerate")
    public Result<Map<String, String>> regenerate(@PathVariable Long id,
                                                  @RequestBody(required = false) Map<String, String> body) {
        Long templateId = (body == null || body.get("templateId") == null)
                ? null : Long.valueOf(body.get("templateId"));
        AurumSaleFile file = saleFileService.regenerate(id, templateId, userContext.getOperatorId());
        return Result.ok(Map.of("fileUrl", file.getFileUrl() == null ? "" : file.getFileUrl()));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        saleFileService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
