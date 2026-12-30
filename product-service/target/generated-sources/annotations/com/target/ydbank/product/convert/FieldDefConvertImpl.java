package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T17:27:15+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class FieldDefConvertImpl implements FieldDefConvert {

    @Override
    public PrdFieldDef toEntity(FieldDefAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        PrdFieldDef prdFieldDef = new PrdFieldDef();

        prdFieldDef.setProdTypeId( dto.getProdTypeId() );
        prdFieldDef.setFieldCode( dto.getFieldCode() );
        prdFieldDef.setFieldName( dto.getFieldName() );
        prdFieldDef.setDataType( dto.getDataType() );
        prdFieldDef.setStage( dto.getStage() );
        prdFieldDef.setGroupName( dto.getGroupName() );
        prdFieldDef.setRequiredFlag( dto.getRequiredFlag() );
        prdFieldDef.setValidateRule( dto.getValidateRule() );
        prdFieldDef.setDictTypeCode( dto.getDictTypeCode() );
        prdFieldDef.setLinkRule( dto.getLinkRule() );
        prdFieldDef.setSortNo( dto.getSortNo() );
        prdFieldDef.setRemark( dto.getRemark() );

        return prdFieldDef;
    }

    @Override
    public void updateEntity(FieldDefUpdateDTO dto, PrdFieldDef entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setFieldName( dto.getFieldName() );
        entity.setDataType( dto.getDataType() );
        entity.setStage( dto.getStage() );
        entity.setGroupName( dto.getGroupName() );
        entity.setRequiredFlag( dto.getRequiredFlag() );
        entity.setValidateRule( dto.getValidateRule() );
        entity.setDictTypeCode( dto.getDictTypeCode() );
        entity.setLinkRule( dto.getLinkRule() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public FieldDefVO toVO(PrdFieldDef entity) {
        if ( entity == null ) {
            return null;
        }

        FieldDefVO fieldDefVO = new FieldDefVO();

        fieldDefVO.setId( entity.getId() );
        fieldDefVO.setProdTypeId( entity.getProdTypeId() );
        fieldDefVO.setDefVersion( entity.getDefVersion() );
        fieldDefVO.setFieldCode( entity.getFieldCode() );
        fieldDefVO.setFieldName( entity.getFieldName() );
        fieldDefVO.setDataType( entity.getDataType() );
        fieldDefVO.setStage( entity.getStage() );
        fieldDefVO.setGroupName( entity.getGroupName() );
        fieldDefVO.setRequiredFlag( entity.getRequiredFlag() );
        fieldDefVO.setValidateRule( entity.getValidateRule() );
        fieldDefVO.setDictTypeCode( entity.getDictTypeCode() );
        fieldDefVO.setLinkRule( entity.getLinkRule() );
        fieldDefVO.setSortNo( entity.getSortNo() );
        fieldDefVO.setStatus( entity.getStatus() );
        fieldDefVO.setRemark( entity.getRemark() );
        fieldDefVO.setCreateTime( entity.getCreateTime() );
        fieldDefVO.setUpdateTime( entity.getUpdateTime() );

        return fieldDefVO;
    }
}
