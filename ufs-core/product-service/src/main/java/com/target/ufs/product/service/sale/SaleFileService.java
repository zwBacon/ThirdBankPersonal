package com.target.ufs.product.service.sale;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.sale.SaleFileUploadReq;
import com.target.ufs.product.entity.sale.AurumSaleFile;

import java.util.List;

public interface SaleFileService {

    Page<AurumSaleFile> page(Integer pageNum, Integer pageSize, String productId,
                             String fileType, String source, String completenessFlag);

    List<AurumSaleFile> listByProduct(Long productId);

    AurumSaleFile get(Long id);

    Long upload(SaleFileUploadReq req, Long operatorId);

    AurumSaleFile generate(Long productId, String docType, Long templateId, Long operatorId);

    AurumSaleFile regenerate(Long id, Long templateId, Long operatorId);

    void delete(Long id);

    /** 1+9 完整性检查：complete + 缺失文件中文名 */
    CompletenessResult checkCompleteness(Long productId);

    /** 发行准入守卫：不完整抛 P5031 */
    void assertComplete(Long productId);

    record CompletenessResult(boolean complete, List<String> missingFiles) {
    }
}
