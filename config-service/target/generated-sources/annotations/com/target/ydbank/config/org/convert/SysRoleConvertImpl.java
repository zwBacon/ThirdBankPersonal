package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleDetailVO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.dto.SysRoleVO;
import com.target.ydbank.config.org.entity.SysRole;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysRoleConvertImpl implements SysRoleConvert {

    @Override
    public SysRole toEntity(SysRoleAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysRole sysRole = new SysRole();

        sysRole.setRoleCode( dto.getRoleCode() );
        sysRole.setRoleName( dto.getRoleName() );
        sysRole.setRemark( dto.getRemark() );

        return sysRole;
    }

    @Override
    public void updateEntity(SysRoleUpdateDTO dto, SysRole entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setRoleName( dto.getRoleName() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysRoleVO toVO(SysRole entity) {
        if ( entity == null ) {
            return null;
        }

        SysRoleVO sysRoleVO = new SysRoleVO();

        sysRoleVO.setId( entity.getId() );
        sysRoleVO.setRoleCode( entity.getRoleCode() );
        sysRoleVO.setRoleName( entity.getRoleName() );
        sysRoleVO.setRoleType( entity.getRoleType() );
        sysRoleVO.setSuperAdminFlag( entity.getSuperAdminFlag() );
        sysRoleVO.setStatus( entity.getStatus() );
        sysRoleVO.setRemark( entity.getRemark() );
        sysRoleVO.setCreateTime( entity.getCreateTime() );
        sysRoleVO.setUpdateTime( entity.getUpdateTime() );

        return sysRoleVO;
    }

    @Override
    public SysRoleDetailVO toDetailVO(SysRole entity) {
        if ( entity == null ) {
            return null;
        }

        SysRoleDetailVO sysRoleDetailVO = new SysRoleDetailVO();

        sysRoleDetailVO.setId( entity.getId() );
        sysRoleDetailVO.setRoleCode( entity.getRoleCode() );
        sysRoleDetailVO.setRoleName( entity.getRoleName() );
        sysRoleDetailVO.setRoleType( entity.getRoleType() );
        sysRoleDetailVO.setSuperAdminFlag( entity.getSuperAdminFlag() );
        sysRoleDetailVO.setStatus( entity.getStatus() );
        sysRoleDetailVO.setRemark( entity.getRemark() );
        sysRoleDetailVO.setCreateTime( entity.getCreateTime() );
        sysRoleDetailVO.setUpdateTime( entity.getUpdateTime() );

        return sysRoleDetailVO;
    }
}
