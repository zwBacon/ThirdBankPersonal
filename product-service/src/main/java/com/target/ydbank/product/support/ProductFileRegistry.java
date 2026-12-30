package com.target.ydbank.product.support;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.target.ydbank.product.entity.PrdProductFile;
import com.target.ydbank.product.enums.ProductFileStatus;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.mapper.PrdProductFileMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * 产品文件登记：审批单与附件统一登记到 prd_product_file，并维护版本与引用标记。
 * <p>
 * 依据 R-032：同名文件生成新版本、保留历史；被审批引用的文件不可删除。
 */
@Component
public class ProductFileRegistry {

    private final PrdProductFileMapper prdProductFileMapper;

    public ProductFileRegistry(PrdProductFileMapper prdProductFileMapper) {
        this.prdProductFileMapper = prdProductFileMapper;
    }

    /**
     * 登记文件：同编码当前版本归档为历史版本，新记录版本号递增。
     */
    public PrdProductFile register(Long productId, String fileCode, String fileName, ProductFileType fileType,
                                   String attachCode, String sourceType, Long fileId) {
        Long operatorId = UserContextHolder.get();
        prdProductFileMapper.archiveEnabledVersions(productId, fileCode, operatorId);
        int versionNo = prdProductFileMapper.selectMaxVersion(productId, fileCode) + 1;
        PrdProductFile file = new PrdProductFile();
        file.setId(IdWorker.getId());
        file.setProductId(productId);
        file.setFileCode(fileCode);
        file.setFileName(fileName);
        file.setFileType(fileType.name());
        file.setAttachCode(attachCode);
        file.setSourceType(sourceType);
        file.setFileId(fileId);
        file.setVersionNo(versionNo);
        file.setRefFlag(0);
        file.setStatus(ProductFileStatus.ENABLED.name());
        try {
            prdProductFileMapper.insert(file);
        } catch (DuplicateKeyException ex) {
            // 唯一索引兜底并发生成同一文件，重取版本号后重试一次
            prdProductFileMapper.archiveEnabledVersions(productId, fileCode, operatorId);
            file.setVersionNo(prdProductFileMapper.selectMaxVersion(productId, fileCode) + 1);
            prdProductFileMapper.insert(file);
        }
        return file;
    }

    /**
     * 审批引用标记：产品当前全部文件置为已引用（R-032）。
     */
    public void markReferenced(Long productId) {
        prdProductFileMapper.markReferenced(productId, UserContextHolder.get());
    }
}
