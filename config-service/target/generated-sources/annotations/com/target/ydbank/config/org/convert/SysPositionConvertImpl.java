package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPositionVO;
import com.target.ydbank.config.org.entity.SysPosition;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysPositionConvertImpl implements SysPositionConvert {

    @Override
    public SysPosition toEntity(SysPositionAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysPosition sysPosition = new SysPosition();

        sysPosition.setPositionCode( dto.getPositionCode() );
        sysPosition.setPositionName( dto.getPositionName() );
        sysPosition.setDeptId( dto.getDeptId() );
        sysPosition.setRoleId( dto.getRoleId() );
        sysPosition.setSortNo( dto.getSortNo() );
        sysPosition.setRemark( dto.getRemark() );

        return sysPosition;
    }

    @Override
    public void updateEntity(SysPositionUpdateDTO dto, SysPosition entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setPositionCode( dto.getPositionCode() );
        entity.setPositionName( dto.getPositionName() );
        entity.setDeptId( dto.getDeptId() );
        entity.setRoleId( dto.getRoleId() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysPositionVO toVO(SysPosition entity) {
        if ( entity == null ) {
            return null;
        }

        SysPositionVO sysPositionVO = new SysPositionVO();

        sysPositionVO.setId( entity.getId() );
        sysPositionVO.setPositionCode( entity.getPositionCode() );
        sysPositionVO.setPositionName( entity.getPositionName() );
        sysPositionVO.setOrgId( entity.getOrgId() );
        sysPositionVO.setDeptId( entity.getDeptId() );
        sysPositionVO.setRoleId( entity.getRoleId() );
        sysPositionVO.setSortNo( entity.getSortNo() );
        sysPositionVO.setStatus( entity.getStatus() );
        sysPositionVO.setRemark( entity.getRemark() );
        sysPositionVO.setCreateTime( entity.getCreateTime() );
        sysPositionVO.setUpdateTime( entity.getUpdateTime() );

        return sysPositionVO;
    }
}
