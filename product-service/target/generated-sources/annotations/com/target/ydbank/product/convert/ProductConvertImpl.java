package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductVO;
import com.target.ydbank.product.entity.PrdProduct;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T17:27:14+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class ProductConvertImpl implements ProductConvert {

    @Override
    public PrdProduct toEntity(ProductSaveDTO dto) {
        if ( dto == null ) {
            return null;
        }

        PrdProduct prdProduct = new PrdProduct();

        prdProduct.setProdCode( dto.getProdCode() );
        prdProduct.setProdName( dto.getProdName() );
        prdProduct.setProdTypeId( dto.getProdTypeId() );
        prdProduct.setCatalogId( dto.getCatalogId() );
        prdProduct.setCurrency( dto.getCurrency() );
        prdProduct.setRemark( dto.getRemark() );

        return prdProduct;
    }

    @Override
    public void updateEntity(ProductSaveDTO dto, PrdProduct entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setProdCode( dto.getProdCode() );
        entity.setProdName( dto.getProdName() );
        entity.setCatalogId( dto.getCatalogId() );
        entity.setCurrency( dto.getCurrency() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public ProductVO toVO(PrdProduct entity) {
        if ( entity == null ) {
            return null;
        }

        ProductVO productVO = new ProductVO();

        productVO.setId( entity.getId() );
        productVO.setProdCode( entity.getProdCode() );
        productVO.setProdName( entity.getProdName() );
        productVO.setProdTypeId( entity.getProdTypeId() );
        productVO.setProdTypeCode( entity.getProdTypeCode() );
        productVO.setCatalogId( entity.getCatalogId() );
        productVO.setCurrency( entity.getCurrency() );
        productVO.setProdStatus( entity.getProdStatus() );
        productVO.setFieldVersion( entity.getFieldVersion() );
        productVO.setMinAmount( entity.getMinAmount() );
        productVO.setExecRate( entity.getExecRate() );
        productVO.setTermValue( entity.getTermValue() );
        productVO.setTermUnit( entity.getTermUnit() );
        productVO.setSaleStartDate( entity.getSaleStartDate() );
        productVO.setSaleEndDate( entity.getSaleEndDate() );
        productVO.setDeclareSubmitTime( entity.getDeclareSubmitTime() );
        productVO.setIssueCompleteFlag( entity.getIssueCompleteFlag() );
        productVO.setShelfStatus( entity.getShelfStatus() );
        productVO.setOwnerUserId( entity.getOwnerUserId() );
        productVO.setCreateBy( entity.getCreateBy() );
        productVO.setCreateTime( entity.getCreateTime() );
        productVO.setUpdateTime( entity.getUpdateTime() );

        return productVO;
    }
}
