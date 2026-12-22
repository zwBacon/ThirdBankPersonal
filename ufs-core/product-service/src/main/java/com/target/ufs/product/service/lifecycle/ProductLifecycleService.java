package com.target.ufs.product.service.lifecycle;


import com.target.ufs.product.dto.request.lifecycle.LifecycleCreateRequest;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;

import java.util.List;

public interface ProductLifecycleService {

    List<AurumProductLifecycle> listByProduct(Long productId);

    void create(LifecycleCreateRequest request, Long operatorId);

    void addNode(Long productId, String nodeStatus, String actionName, String remark, Long operatorId);
}