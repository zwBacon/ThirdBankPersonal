package com.target.ufs.product.service.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.product.dto.request.template.TemplateInstantiateRequest;
import com.target.ufs.product.dto.request.template.TemplateSaveRequest;
import com.target.ufs.product.entity.template.AurumProductTemplate;


public interface ProductTemplateService extends IService<AurumProductTemplate> {

    Page<AurumProductTemplate> pageTemplates(Integer pageNum, Integer pageSize,
                                             String keyword, String productType, String status, String deleteFlag);

    AurumProductTemplate detail(Long id);

    Long create(TemplateSaveRequest request, Long operatorId);

    void update(Long id, TemplateSaveRequest request, Long operatorId);

    void delete(Long id, Long operatorId);

    /**
     * 模板实例化（旧接口）。
     *
     * @deprecated v2.3.0 起前端改为组装完整 {@code ProductCreateReq} 后直接调
     *             {@code POST /products}，由 {@code AurumProductServiceImpl#createProduct}
     *             根据 {@code templateId} 加载模板 + 回填 {@code templateName} + {@code usageCount++}。
     *             本方法保留仅为兼容旧调用方，新代码禁用。
     */
     @Deprecated
    Long instantiate(Long templateId, TemplateInstantiateRequest request, Long operatorId);
}
