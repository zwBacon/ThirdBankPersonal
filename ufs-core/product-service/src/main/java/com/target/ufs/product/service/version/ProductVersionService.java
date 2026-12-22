package com.target.ufs.product.service.version;

import com.target.ufs.product.dto.response.version.VersionCompareVO;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.change.AurumProductChangeImpact;
import com.target.ufs.product.entity.change.AurumProductChangeItem;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.version.AurumProductVersion;

import java.util.List;

public interface ProductVersionService {

    List<AurumProductVersion> listByProduct(Long productId);

    /** M8：返回新建的 versionId（供 3.23.7 apply 透传给前端） */
    Long createSnapshot(AurumProduct product, AurumProductChange change,
                        List<AurumProductChangeItem> items, AurumProductChangeImpact impact,
                        Long operatorId);

    VersionCompareVO compare(Long versionId, Long baseVersionId);
}