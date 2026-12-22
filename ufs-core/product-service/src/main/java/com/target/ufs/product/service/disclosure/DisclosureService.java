package com.target.ufs.product.service.disclosure;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.disclosure.DisclosureSaveReq;
import com.target.ufs.product.entity.disclosure.AurumDisclosure;

import java.util.List;

public interface DisclosureService {

    Page<AurumDisclosure> page(Integer pageNum, Integer pageSize, String productId,
                               String disclosureType, String completionStatus,
                               String planDateStart, String planDateEnd);

    List<AurumDisclosure> listByProduct(Long productId);

    AurumDisclosure detail(Long id);

    Long create(DisclosureSaveReq req, Long operatorId);

    void update(Long id, DisclosureSaveReq req, Long operatorId);

    void complete(Long id, DisclosureSaveReq req, Long operatorId);

    void delete(Long id);
}
