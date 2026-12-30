package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.dto.ProdTypeVO;
import com.target.ydbank.product.entity.PrdType;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T17:27:15+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class ProdTypeConvertImpl implements ProdTypeConvert {

    @Override
    public PrdType toEntity(ProdTypeAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        PrdType prdType = new PrdType();

        prdType.setProdTypeCode( dto.getProdTypeCode() );
        prdType.setProdTypeName( dto.getProdTypeName() );
        prdType.setCategory( dto.getCategory() );
        prdType.setSortNo( dto.getSortNo() );
        prdType.setRemark( dto.getRemark() );

        return prdType;
    }

    @Override
    public void updateEntity(ProdTypeUpdateDTO dto, PrdType entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setProdTypeName( dto.getProdTypeName() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public ProdTypeVO toVO(PrdType entity) {
        if ( entity == null ) {
            return null;
        }

        ProdTypeVO prodTypeVO = new ProdTypeVO();

        prodTypeVO.setId( entity.getId() );
        prodTypeVO.setProdTypeCode( entity.getProdTypeCode() );
        prodTypeVO.setProdTypeName( entity.getProdTypeName() );
        prodTypeVO.setCategory( entity.getCategory() );
        prodTypeVO.setFieldVersion( entity.getFieldVersion() );
        prodTypeVO.setSortNo( entity.getSortNo() );
        prodTypeVO.setStatus( entity.getStatus() );
        prodTypeVO.setRemark( entity.getRemark() );
        prodTypeVO.setCreateTime( entity.getCreateTime() );
        prodTypeVO.setUpdateTime( entity.getUpdateTime() );

        return prodTypeVO;
    }
}
