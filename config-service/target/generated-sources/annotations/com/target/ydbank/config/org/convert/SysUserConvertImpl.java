package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.dto.SysUserUpdateDTO;
import com.target.ydbank.config.org.dto.SysUserVO;
import com.target.ydbank.config.org.entity.SysUser;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysUserConvertImpl implements SysUserConvert {

    @Override
    public SysUser toEntity(SysUserAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysUser sysUser = new SysUser();

        sysUser.setUsername( dto.getUsername() );
        sysUser.setRealName( dto.getRealName() );
        sysUser.setOrgId( dto.getOrgId() );
        sysUser.setDeptId( dto.getDeptId() );
        sysUser.setPositionId( dto.getPositionId() );
        sysUser.setMobile( dto.getMobile() );
        sysUser.setEmail( dto.getEmail() );
        sysUser.setPhone( dto.getPhone() );
        sysUser.setAddress( dto.getAddress() );
        sysUser.setAvatar( dto.getAvatar() );
        sysUser.setApprovalEnabled( dto.getApprovalEnabled() );
        sysUser.setRemark( dto.getRemark() );

        return sysUser;
    }

    @Override
    public void updateEntity(SysUserUpdateDTO dto, SysUser entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setUsername( dto.getUsername() );
        entity.setRealName( dto.getRealName() );
        entity.setOrgId( dto.getOrgId() );
        entity.setDeptId( dto.getDeptId() );
        entity.setPositionId( dto.getPositionId() );
        entity.setMobile( dto.getMobile() );
        entity.setEmail( dto.getEmail() );
        entity.setPhone( dto.getPhone() );
        entity.setAddress( dto.getAddress() );
        entity.setAvatar( dto.getAvatar() );
        entity.setApprovalEnabled( dto.getApprovalEnabled() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysUserVO toVO(SysUser entity) {
        if ( entity == null ) {
            return null;
        }

        SysUserVO sysUserVO = new SysUserVO();

        sysUserVO.setId( entity.getId() );
        sysUserVO.setUsername( entity.getUsername() );
        sysUserVO.setRealName( entity.getRealName() );
        sysUserVO.setOrgId( entity.getOrgId() );
        sysUserVO.setDeptId( entity.getDeptId() );
        sysUserVO.setPositionId( entity.getPositionId() );
        sysUserVO.setRoleId( entity.getRoleId() );
        sysUserVO.setMobile( entity.getMobile() );
        sysUserVO.setEmail( entity.getEmail() );
        sysUserVO.setPhone( entity.getPhone() );
        sysUserVO.setAddress( entity.getAddress() );
        sysUserVO.setAvatar( entity.getAvatar() );
        sysUserVO.setStatus( entity.getStatus() );
        sysUserVO.setFirstLoginFlag( entity.getFirstLoginFlag() );
        sysUserVO.setApprovalEnabled( entity.getApprovalEnabled() );
        sysUserVO.setSuperAdminFlag( entity.getSuperAdminFlag() );
        sysUserVO.setLastLoginTime( entity.getLastLoginTime() );
        sysUserVO.setRemark( entity.getRemark() );
        sysUserVO.setCreateTime( entity.getCreateTime() );
        sysUserVO.setUpdateTime( entity.getUpdateTime() );

        return sysUserVO;
    }
}
