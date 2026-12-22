package com.target.ufs.product.service.doc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.doc.DocTemplateSaveReq;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.doc.AurumDocTemplate;

import java.util.List;

public interface DocTemplateService {

    Page<AurumDocTemplate> page(Integer pageNum, Integer pageSize, String docType,
                                String businessLine, String status, String keyword);

    AurumDocTemplate detail(Long id);

    List<AurumDictItem> docTypes();

    Long create(DocTemplateSaveReq req, Long operatorId);

    void update(Long id, DocTemplateSaveReq req, Long operatorId);

    void delete(Long id);

    void publish(Long id, Long operatorId);

    void deprecate(Long id, Long operatorId);

    List<AurumDocTemplate> applicable(Long productId, String productType, String businessLine);

    /** 匹配已发布模板（生成销售文件用） */
    AurumDocTemplate requirePublished(String docType, String productType, String businessLine);
}
