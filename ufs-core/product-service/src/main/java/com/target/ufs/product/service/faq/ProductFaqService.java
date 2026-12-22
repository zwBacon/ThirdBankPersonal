package com.target.ufs.product.service.faq;

import com.target.ufs.product.dto.request.faq.FaqSaveRequest;
import com.target.ufs.product.entity.faq.AurumProductFaq;

import java.util.List;

public interface ProductFaqService {

    List<AurumProductFaq> listByProduct(Long productId);

    /**
     * 单条新增 FAQ（文档 3.6.2）
     * 与 {@link #saveBatch(List, Long)} 语义不同：不触发该产品已有 FAQ 的删除。
     */
    Long addOne(FaqSaveRequest faq, Long operatorId);

    /**
     * 全量覆盖保存（编辑页专用，会先清空该产品所有 FAQ）。
     */
    void saveBatch(List<FaqSaveRequest> faqs, Long operatorId);

    void update(Long id, FaqSaveRequest faq, Long operatorId);

    void delete(Long id);
}