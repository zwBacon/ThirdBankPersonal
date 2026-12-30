package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.dto.CatalogVO;
import com.target.ydbank.product.entity.PrdCatalog;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T17:27:15+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class CatalogConvertImpl implements CatalogConvert {

    @Override
    public PrdCatalog toEntity(CatalogAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        PrdCatalog prdCatalog = new PrdCatalog();

        prdCatalog.setCatalogCode( dto.getCatalogCode() );
        prdCatalog.setCatalogName( dto.getCatalogName() );
        prdCatalog.setParentId( dto.getParentId() );
        prdCatalog.setSortNo( dto.getSortNo() );
        prdCatalog.setRemark( dto.getRemark() );

        return prdCatalog;
    }

    @Override
    public void updateEntity(CatalogUpdateDTO dto, PrdCatalog entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setCatalogName( dto.getCatalogName() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public CatalogVO toVO(PrdCatalog entity) {
        if ( entity == null ) {
            return null;
        }

        CatalogVO catalogVO = new CatalogVO();

        catalogVO.setId( entity.getId() );
        catalogVO.setCatalogCode( entity.getCatalogCode() );
        catalogVO.setCatalogName( entity.getCatalogName() );
        catalogVO.setParentId( entity.getParentId() );
        catalogVO.setCatalogPath( entity.getCatalogPath() );
        catalogVO.setCatalogLevel( entity.getCatalogLevel() );
        catalogVO.setSortNo( entity.getSortNo() );
        catalogVO.setStatus( entity.getStatus() );
        catalogVO.setRemark( entity.getRemark() );
        catalogVO.setCreateTime( entity.getCreateTime() );
        catalogVO.setUpdateTime( entity.getUpdateTime() );

        return catalogVO;
    }
}
