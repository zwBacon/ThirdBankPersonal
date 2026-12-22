package com.target.ufs.product.service.product;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.feature.FeatureSetsUpdateReq;
import com.target.ufs.product.dto.request.product.*;
import com.target.ufs.product.dto.response.feature.FeatureSetsVO;
import com.target.ufs.product.dto.response.product.AllowedActionsResp;
import com.target.ufs.product.dto.response.product.CheckApprovalResp;
import com.target.ufs.product.dto.response.product.ProductFullDetailVO;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.featureconfig.FeatureConfig;
import com.target.ufs.product.featureconfig.FieldValidation;

import java.util.List;
import java.util.Map;

/**
 * 产品 Service 接口（v2.0.0 重构，API_CONTRACT v1.0.3 #3~#25）。
 *
 * <p><b>v2.0.0 新增方法</b>：</p>
 * <ul>
 *   <li>{@link #getFeatureSets(Long)} —— 查 4 特性集（#17）</li>
 *   <li>{@link #updateFeatureSets(Long, FeatureSetsUpdateReq, Long)} —— 更新特性集（#18）</li>
 *   <li>{@link #getAllowedActions(Long, UserContext)} —— 状态机动作（#22）</li>
 *   <li>{@link #checkApproval(Long, CheckApprovalReq)} —— 保存前审批检查（#21）</li>
 *   <li>{@link #getFeatureConfig(String)} —— Schema（#15）</li>
 *   <li>{@link #getFieldValidations(String)} —— 校验规则（#20）</li>
 * </ul>
 *
 * <p><b>v2.0.0 变更方法</b>：</p>
 * <ul>
 *   <li>{@link #createProduct} —— 白名单过滤 + next-code 校验 + 4 特性集创建 + 数据权限（§11.1）</li>
 *   <li>{@link #updateProduct} —— 白名单 + 乐观锁 + 数据权限（§11.2）</li>
 *   <li>{@link #getFullDetail} —— 扩 9 段（§7.4）</li>
 *   <li>{@link #deleteProduct} —— 级联软删 6 表（§11.7）</li>
 *   <li>{@link #copyProduct} —— copyScope 分支（§11.8）</li>
 * </ul>
 */
public interface AurumProductService extends IService<AurumProduct> {

    // ==================== 基础 CRUD ====================

    Page<AurumProduct> pageProducts(ProductPageRequest request);

    /** 草稿箱分页：仅返回 product_status=DRAFT 的产品（台账 / 看板共用） */
    Page<AurumProduct> pageDrafts(ProductPageRequest request);

    AurumProduct getProductDetail(Long id);

    /** v2.0.0：白名单 + next-code 校验 + 4 特性集创建 + 数据权限（§11.1） */
    Long createProduct(ProductCreateRequest request, Long operatorId);

    /**
     * 创建产品。
     *
     * @param draft {@code true}=保存草稿（只校验已填字段格式，不校验必填）；
     *              {@code false}=正式提交（全量校验）
     */
    Long createProduct(ProductCreateRequest request, Long operatorId, boolean draft);

    /**
     * 保存草稿内容（仅允许 DRAFT 状态，产品编码保持不变）。
     *
     * @param draft {@code true}=保存草稿；{@code false}=提交前正式校验并落库
     */
    void saveDraft(Long id, ProductCreateRequest request, Long operatorId, boolean draft);

    /** v2.0.0：白名单 + 乐观锁 + 数据权限（§11.2） */
    void updateProduct(Long id, ProductUpdateRequest request, Long operatorId);

    /** v2.0.0：扩 9 段（§7.4） */
    ProductFullDetailVO getFullDetail(Long id);

    /** v2.0.0：级联软删 6 表（§11.7） */
    void deleteProduct(Long id, Long operatorId);

    /** v2.0.0：copyScope 分支（§11.8） */
    Long copyProduct(Long sourceId, ProductCopyRequest request, Long operatorId);

    Long saveAsTemplate(Long productId, ProductSaveAsTemplateRequest request, Long operatorId);

    Map<String, Object> batchShelf(List<String> productIds, String actionType,
                                   String channels, String effectiveDate,
                                   boolean needApproval, Long operatorId);

    Map<String, Object> batchDelete(List<String> productIds, Long operatorId);

    Map<String, String> exportProducts(ProductExportRequest request);

    /** v2.1 三维状态计数：{lifecycleCount, approvalCount, channelCount} */
    com.target.ufs.product.dto.response.product.ProductStatusCountVO getStatusCount(ProductPageRequest request);

    // ==================== v2.0.0 新增 ====================

    /** 查 4 特性集（#17） */
    FeatureSetsVO getFeatureSets(Long productId);

    /** 更新特性集（#18） */
    void updateFeatureSets(Long productId, FeatureSetsUpdateReq request, Long operatorId);

    /** 状态机动作（#22） */
    AllowedActionsResp getAllowedActions(Long productId, UserContext userContext);

    /** 保存前审批检查（#21） */
    CheckApprovalResp checkApproval(Long productId, CheckApprovalReq request);

    /** Schema（#15 委托 ProductFeatureConfig） */
    FeatureConfig getFeatureConfig(String productType);

    /** 校验规则（#20 委托 ProductFeatureConfig） */
    List<FieldValidation> getFieldValidations(String productType);

        // ==================== v2.0.0 补充（批次 9 追加） ====================

    /**
     * 提交审批（#16，{@code POST /products/{id}/submit}）。
     * <p>回填 {@code approval_flow_code} 并调用 {@code ApprovalService.startApproval}。</p>
     *
     * @param productId 产品 ID
     * @param flowId    审批流 ID
     * @param operatorId 操作人
     * @return {@code instanceId} + {@code instanceCode}
     */
    com.target.ufs.product.dto.response.change.SubmitResultVO submitProduct(
            Long productId, Long flowId, Long operatorId);

    /**
     * 保存并提交审批（新建产品页「提交审批」）。
     * <p>先按正式提交口径全量校验并保存草稿数据，再创建审批实例并驱动产品进入审批中。</p>
     */
    com.target.ufs.product.dto.response.change.SubmitResultVO submitForApproval(
            Long productId, com.target.ufs.product.dto.request.product.ProductCreateRequest request,
            Long flowId, Long operatorId);

    /**
     * 启用 / 停用（#19，{@code POST /products/{id}/activate}）。
     * <p>仅切换 {@code feature_compliance.product_active_flag}（P0-10 裁决：与 product_status 独立）。</p>
     *
     * @param productId 产品 ID
     * @param activeFlag 'TRUE' / 'FALSE'
     * @param operatorId 操作人
     */
    void activateProduct(Long productId, String activeFlag, Long operatorId);

    /**
     * 批量查状态机动作（#23，{@code POST /products/batch-allowed-actions}）。
     *
     * @param ids 产品 ID 列表
     * @param uc  当前用户上下文
     * @return {@code Array<{id, actions}>}（顺序与 ids 一致）
     */
    List<Map<String, Object>> batchAllowedActions(List<Long> ids,
                                                  com.target.ufs.product.common.context.UserContext uc);

    /**
     * 生成 / 预占产品编码（#24，{@code GET /products/next-code}）。
     *
     * @param productType 产品类型（决定编码前缀）
     * @param reserve     true=预占；false=纯预览
     * @return {@link com.target.ufs.product.dto.response.product.NextCodeResp}
     */
    com.target.ufs.product.dto.response.product.NextCodeResp nextCode(String productType, boolean reserve);

    /**
     * 导出模板列定义（#25，{@code GET /products/export-template}）。
     *
     * @param productType 产品类型
     * @return {@code [{fieldCode, fieldLabel, order}]}
     */
    List<Map<String, Object>> exportTemplate(String productType);
}
