package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.dto.SysOrgVO;
import com.target.ydbank.config.org.entity.SysOrg;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysOrgConvertImpl implements SysOrgConvert {

    @Override
    public SysOrg toEntity(SysOrgAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysOrg sysOrg = new SysOrg();

        sysOrg.setOrgCode( dto.getOrgCode() );
        sysOrg.setOrgName( dto.getOrgName() );
        sysOrg.setOrgType( dto.getOrgType() );
        sysOrg.setParentId( dto.getParentId() );
        sysOrg.setSortNo( dto.getSortNo() );
        sysOrg.setContactName( dto.getContactName() );
        sysOrg.setContactPhone( dto.getContactPhone() );
        sysOrg.setRemark( dto.getRemark() );

        return sysOrg;
    }

    @Override
    public void updateEntity(SysOrgUpdateDTO dto, SysOrg entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setOrgName( dto.getOrgName() );
        entity.setOrgType( dto.getOrgType() );
        entity.setParentId( dto.getParentId() );
        entity.setSortNo( dto.getSortNo() );
        entity.setContactName( dto.getContactName() );
        entity.setContactPhone( dto.getContactPhone() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysOrgVO toVO(SysOrg entity) {
        if ( entity == null ) {
            return null;
        }

        SysOrgVO sysOrgVO = new SysOrgVO();

        sysOrgVO.setId( entity.getId() );
        sysOrgVO.setOrgCode( entity.getOrgCode() );
        sysOrgVO.setOrgName( entity.getOrgName() );
        sysOrgVO.setOrgType( entity.getOrgType() );
        sysOrgVO.setParentId( entity.getParentId() );
        sysOrgVO.setOrgPath( entity.getOrgPath() );
        sysOrgVO.setOrgLevel( entity.getOrgLevel() );
        sysOrgVO.setSortNo( entity.getSortNo() );
        sysOrgVO.setContactName( entity.getContactName() );
        sysOrgVO.setContactPhone( entity.getContactPhone() );
        sysOrgVO.setStatus( entity.getStatus() );
        sysOrgVO.setRemark( entity.getRemark() );
        sysOrgVO.setCreateTime( entity.getCreateTime() );
        sysOrgVO.setUpdateTime( entity.getUpdateTime() );

        return sysOrgVO;
    }
}
