package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.dto.AttachTypeVO;
import com.target.ydbank.product.entity.PrdAttachType;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T17:27:15+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class AttachTypeConvertImpl implements AttachTypeConvert {

    @Override
    public PrdAttachType toEntity(AttachTypeAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        PrdAttachType prdAttachType = new PrdAttachType();

        prdAttachType.setProdTypeId( dto.getProdTypeId() );
        prdAttachType.setAttachCode( dto.getAttachCode() );
        prdAttachType.setAttachName( dto.getAttachName() );
        prdAttachType.setRequiredFlag( dto.getRequiredFlag() );
        prdAttachType.setGenerableFlag( dto.getGenerableFlag() );
        prdAttachType.setDocTemplateId( dto.getDocTemplateId() );
        prdAttachType.setSortNo( dto.getSortNo() );
        prdAttachType.setRemark( dto.getRemark() );

        return prdAttachType;
    }

    @Override
    public void updateEntity(AttachTypeUpdateDTO dto, PrdAttachType entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setAttachName( dto.getAttachName() );
        entity.setRequiredFlag( dto.getRequiredFlag() );
        entity.setGenerableFlag( dto.getGenerableFlag() );
        entity.setDocTemplateId( dto.getDocTemplateId() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public AttachTypeVO toVO(PrdAttachType entity) {
        if ( entity == null ) {
            return null;
        }

        AttachTypeVO attachTypeVO = new AttachTypeVO();

        attachTypeVO.setId( entity.getId() );
        attachTypeVO.setProdTypeId( entity.getProdTypeId() );
        attachTypeVO.setAttachCode( entity.getAttachCode() );
        attachTypeVO.setAttachName( entity.getAttachName() );
        attachTypeVO.setRequiredFlag( entity.getRequiredFlag() );
        attachTypeVO.setGenerableFlag( entity.getGenerableFlag() );
        attachTypeVO.setDocTemplateId( entity.getDocTemplateId() );
        attachTypeVO.setSortNo( entity.getSortNo() );
        attachTypeVO.setStatus( entity.getStatus() );
        attachTypeVO.setRemark( entity.getRemark() );
        attachTypeVO.setCreateTime( entity.getCreateTime() );
        attachTypeVO.setUpdateTime( entity.getUpdateTime() );

        return attachTypeVO;
    }
}
