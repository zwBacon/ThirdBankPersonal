package com.target.ufs.product.service.param;


import com.target.ufs.product.dto.request.param.ProductParamSaveRequest;
import com.target.ufs.product.dto.response.param.ProductParamVO;
import com.target.ufs.product.entity.param.AurumProductParamVersion;

import java.util.List;

public interface ProductParamService {
    ProductParamVO getByProduct(Long productId);

    void saveParams(ProductParamSaveRequest request, Long operatorId);

    /** 版本列表（新版本在前） */
    List<AurumProductParamVersion> listVersions(Long productId);

    /** 版本详情（含参数快照） */
    AurumProductParamVersion getVersion(Long versionId);

    /** 版本参数内容（回滚前预览），结构与 getByProduct 一致 */
    ProductParamVO getVersionParams(Long versionId);

    /** 发布某版本（versionId 为空时发布最新版本），返回被发布的版本 ID */
    Long publish(Long productId, Long versionId, Long operatorId);

    /** 回滚到指定版本，返回新生成的 ROLLBACK 版本 ID */
    Long rollback(Long productId, Long versionId, Long operatorId);
}
