package com.target.ufs.product.controller.product;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.annotation.Idempotent;
import com.target.ufs.product.dto.request.feature.FeatureSetsUpdateReq;
import com.target.ufs.product.dto.request.product.BatchDeleteRequest;
import com.target.ufs.product.dto.request.product.BatchShelfRequest;
import com.target.ufs.product.dto.request.product.CheckApprovalReq;
import com.target.ufs.product.dto.request.product.ProductCopyRequest;
import com.target.ufs.product.dto.request.product.ProductCreateRequest;
import com.target.ufs.product.dto.request.product.ProductExportRequest;
import com.target.ufs.product.dto.request.product.ProductPageRequest;
import com.target.ufs.product.dto.request.product.ProductSaveAsTemplateRequest;
import com.target.ufs.product.dto.request.product.ProductUpdateRequest;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.dto.response.common.CountsVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.feature.FeatureSetsVO;
import com.target.ufs.product.dto.response.product.AllowedActionsResp;
import com.target.ufs.product.dto.response.product.CheckApprovalResp;
import com.target.ufs.product.dto.response.product.NextCodeResp;
import com.target.ufs.product.dto.response.product.ProductFullDetailVO;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.featureconfig.FeatureConfig;
import com.target.ufs.product.featureconfig.FieldValidation;
import com.target.ufs.product.service.product.AurumProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 产品管理 Controller（v2.0.0 扩展，API_CONTRACT v1.0.3 §3.2 共 23 个接口 #3~#25）。
 *
 * <p><b>v2.0.0 新增接口</b>：</p>
 * <ul>
 *   <li>#15 {@code GET /products/feature-config} —— Schema 驱动</li>
 *   <li>#16 {@code POST /products/{id}/submit} —— 提交审批</li>
 *   <li>#17 {@code GET /products/{id}/feature-sets} —— 查 4 特性集</li>
 *   <li>#18 {@code PUT /products/{id}/feature-sets} —— 更新 4 特性集</li>
 *   <li>#19 {@code POST /products/{id}/activate} —— 启用/停用</li>
 *   <li>#20 {@code GET /products/field-validations} —— 字段校验规则</li>
 *   <li>#21 {@code POST /products/{id}/check-approval} —— 保存前审批检查</li>
 *   <li>#22 {@code GET /products/{id}/allowed-actions} —— 状态机动作</li>
 *   <li>#23 {@code POST /products/batch-allowed-actions} —— 批量查状态机</li>
 *   <li>#24 {@code GET /products/next-code} —— 生成/预占产品编码</li>
 *   <li>#25 {@code GET /products/export-template} —— 导出模板列</li>
 * </ul>
 *
 * <p><b>幂等标注</b>（PRODUCT_BACKEND v2.0.1 §3.13）：#6 / #9 / #10 / #11 / #12 / #16 / #24（GET）标 {@link Idempotent}。</p>
 */
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class AurumProductController {

    private final AurumProductService productService;
    private final UserContext userContext;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    /* ==================== #3 / #14 分页 / 状态计数 ==================== */

    @GetMapping("/page")
    public Result<Page<AurumProduct>> page(ProductPageRequest request) {
        return Result.ok(productService.pageProducts(request));
    }

    @GetMapping("/status-count")
    public Result<com.target.ufs.product.dto.response.product.ProductStatusCountVO> statusCount(
            ProductPageRequest request) {
        return Result.ok(productService.getStatusCount(request));
    }

    /* ==================== #4 / #5 详情 ==================== */

    @GetMapping("/{id}")
    public Result<AurumProduct> detail(@PathVariable Long id) {
        return Result.ok(productService.getProductDetail(id));
    }

    @GetMapping("/{id}/full-detail")
    public Result<ProductFullDetailVO> fullDetail(@PathVariable Long id) {
        return Result.ok(productService.getFullDetail(id));
    }

    /* ==================== #6 创建（幂等） ==================== */

    @PostMapping
    @Idempotent
    public Result<IdVO> create(@RequestBody ProductCreateRequest request) {
        return Result.ok(IdVO.of(productService.createProduct(
                request, userContext.getOperatorId(), false)));
    }

    /* ==================== 草稿箱（创建 / 续编 / 分页 / 删除） ==================== */

    /**
     * 草稿分页：仅返回 product_status=DRAFT 的产品，供新建页「选用草稿」、
     * 产品台账草稿视图与产品看板草稿卡使用。
     */
    @GetMapping("/drafts/page")
    public Result<Page<AurumProduct>> draftPage(ProductPageRequest request) {
        return Result.ok(productService.pageDrafts(request));
    }

    /**
     * 新建草稿：只要求基础与分类信息，其余模块按已填内容做门控校验。
     * 草稿会立即占用产品编码（编码落库，后续新建产品取新编码）。
     */
    @PostMapping("/drafts")
    @Idempotent
    public Result<IdVO> createDraft(@RequestBody ProductCreateRequest request) {
        return Result.ok(IdVO.of(productService.createProduct(
                request, userContext.getOperatorId(), true)));
    }

    /** 续编草稿：仅 DRAFT 状态可编辑，产品编码保持不变。 */
    @PutMapping("/drafts/{id}")
    public Result<Boolean> updateDraft(@PathVariable Long id,
                                       @RequestBody ProductCreateRequest request) {
        productService.saveDraft(id, request, userContext.getOperatorId(), true);
        return Result.ok(Boolean.TRUE);
    }

    /** 删除草稿：复用产品级联删除（仅草稿箱入口使用）。 */
    @DeleteMapping("/drafts/{id}")
    public Result<Boolean> deleteDraft(@PathVariable Long id) {
        productService.deleteProduct(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== #7 更新（乐观锁；不加幂等） ==================== */

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody ProductUpdateRequest request) {
        productService.updateProduct(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== #8 删除（级联软删，§11.7） ==================== */

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productService.deleteProduct(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== #9 复制（幂等，§11.8） ==================== */

    @PostMapping("/{id}/copy")
    @Idempotent
    public Result<IdVO> copy(@PathVariable Long id, @Valid @RequestBody ProductCopyRequest request) {
        return Result.ok(IdVO.of(productService.copyProduct(id, request, userContext.getOperatorId())));
    }

    /* ==================== #10 保存为模板（幂等） ==================== */

    @PostMapping("/{id}/save-as-template")
    @Idempotent
    public Result<IdVO> saveAsTemplate(@PathVariable Long id,
                                       @Valid @RequestBody ProductSaveAsTemplateRequest request) {
        return Result.ok(IdVO.of(productService.saveAsTemplate(id, request, userContext.getOperatorId())));
    }

    /* ==================== #11 批量上下架（幂等） ==================== */

    @PostMapping("/batch-shelf")
    @Idempotent
    public Result<Map<String, Object>> batchShelf(@Valid @RequestBody BatchShelfRequest request) {
        return Result.ok(productService.batchShelf(
                request.getProductIds(),
                request.getActionType(),
                request.getChannels(),
                request.getEffectiveDate(),
                "TRUE".equalsIgnoreCase(request.getNeedApproval()),
                userContext.getOperatorId()));
    }

    /* ==================== #12 批量删除（幂等） ==================== */

    @PostMapping("/batch-delete")
    @Idempotent
    public Result<Map<String, Object>> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        return Result.ok(productService.batchDelete(request.getProductIds(), userContext.getOperatorId()));
    }

    /* ==================== #13 导出 ==================== */

    @PostMapping("/export")
    public Result<Map<String, String>> export(@RequestBody ProductExportRequest request) {
        return Result.ok(productService.exportProducts(request));
    }

    /* ==================== #15 Schema 驱动（v2.0.0 新增） ==================== */

    @GetMapping("/feature-config")
    public Result<FeatureConfig> featureConfig(@RequestParam String productType) {
        return Result.ok(productService.getFeatureConfig(productType));
    }

    /* ==================== #16 提交审批（v2.0.0 新增，幂等） ==================== */

    @PostMapping("/{id}/submit")
    @Idempotent
    public Result<SubmitResultVO> submit(@PathVariable Long id,
                                         @RequestBody Map<String, Object> body) {
        Long flowId = parseLong(body == null ? null : body.get("flowId"));
        return Result.ok(productService.submitProduct(id, flowId, userContext.getOperatorId()));
    }

    /* ==================== #16b 保存并提交审批（新建产品页） ==================== */

    @PostMapping("/{id}/submit-approval")
    public Result<SubmitResultVO> submitApproval(@PathVariable Long id,
                                                 @RequestBody Map<String, Object> body) {
        Long flowId = parseLong(body == null ? null : body.get("flowId"));
        ProductCreateRequest request = objectMapper.convertValue(
                body == null ? Map.of() : body.get("product"), ProductCreateRequest.class);
        return Result.ok(productService.submitForApproval(
                id, request, flowId, userContext.getOperatorId()));
    }

    /* ==================== #17 / #18 4 特性集（v2.0.0 新增） ==================== */

    @GetMapping("/{id}/feature-sets")
    public Result<FeatureSetsVO> getFeatureSets(@PathVariable Long id) {
        return Result.ok(productService.getFeatureSets(id));
    }

    @PutMapping("/{id}/feature-sets")
    public Result<Boolean> updateFeatureSets(@PathVariable Long id,
                                             @Valid @RequestBody FeatureSetsUpdateReq request) {
        productService.updateFeatureSets(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== #19 启用/停用（v2.0.0 新增，幂等） ==================== */

    @PostMapping("/{id}/activate")
    @Idempotent
    public Result<Boolean> activate(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Object flag = body == null ? null : body.get("activeFlag");
        productService.activateProduct(id, flag == null ? null : String.valueOf(flag),
                userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== #20 字段校验规则（v2.0.0 新增） ==================== */

    @GetMapping("/field-validations")
    public Result<List<FieldValidation>> fieldValidations(@RequestParam String productType) {
        return Result.ok(productService.getFieldValidations(productType));
    }

    /* ==================== #21 保存前审批检查（v2.0.0 新增） ==================== */

    @PostMapping("/{id}/check-approval")
    public Result<CheckApprovalResp> checkApproval(@PathVariable Long id,
                                                   @Valid @RequestBody CheckApprovalReq request) {
        return Result.ok(productService.checkApproval(id, request));
    }

    /* ==================== #22 状态机动作（v2.0.0 新增） ==================== */

    @GetMapping("/{id}/allowed-actions")
    public Result<AllowedActionsResp> allowedActions(@PathVariable Long id) {
        return Result.ok(productService.getAllowedActions(id, userContext));
    }

    /* ==================== #23 批量查状态机（v2.0.0 新增，幂等） ==================== */

    @PostMapping("/batch-allowed-actions")
    @Idempotent
    public Result<List<Map<String, Object>>> batchAllowedActions(@RequestBody Map<String, Object> body) {
        List<Long> ids = parseIds(body == null ? null : body.get("ids"));
        return Result.ok(productService.batchAllowedActions(ids, userContext));
    }

    /* ==================== #24 产品编码生成/预占（v2.0.0 新增，幂等） ==================== */

    @GetMapping("/next-code")
    @Idempotent
    public Result<NextCodeResp> nextCode(@RequestParam String productType,
                                         @RequestParam(defaultValue = "false") boolean reserve) {
        return Result.ok(productService.nextCode(productType, reserve));
    }

    /* ==================== #25 导出模板列（v2.0.0 新增） ==================== */

    @GetMapping("/export-template")
    public Result<Map<String, Object>> exportTemplate(@RequestParam String productType) {
        List<Map<String, Object>> columns = productService.exportTemplate(productType);
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("columns", columns);
        return Result.ok(data);
    }

    /* ==================== 私有工具 ==================== */

    private Long parseLong(Object o) {
        if (o == null) return null;
        try {
            return Long.valueOf(String.valueOf(o));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Long> parseIds(Object o) {
        if (!(o instanceof List<?> raw)) return List.of();
        return raw.stream()
                .map(String::valueOf)
                .map(s -> {
                    try { return Long.valueOf(s); } catch (Exception e) { return null; }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
