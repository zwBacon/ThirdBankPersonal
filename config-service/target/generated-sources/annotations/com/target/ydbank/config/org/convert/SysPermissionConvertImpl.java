package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysPermissionVO;
import com.target.ydbank.config.org.entity.SysPermission;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysPermissionConvertImpl implements SysPermissionConvert {

    @Override
    public SysPermissionVO toVO(SysPermission entity) {
        if ( entity == null ) {
            return null;
        }

        SysPermissionVO sysPermissionVO = new SysPermissionVO();

        sysPermissionVO.setId( entity.getId() );
        sysPermissionVO.setModuleCode( entity.getModuleCode() );
        sysPermissionVO.setMenuId( entity.getMenuId() );
        sysPermissionVO.setPermCode( entity.getPermCode() );
        sysPermissionVO.setPermName( entity.getPermName() );
        sysPermissionVO.setPermType( entity.getPermType() );
        sysPermissionVO.setGroupName( entity.getGroupName() );
        sysPermissionVO.setStatus( entity.getStatus() );
        sysPermissionVO.setRemark( entity.getRemark() );
        sysPermissionVO.setCreateTime( entity.getCreateTime() );
        sysPermissionVO.setUpdateTime( entity.getUpdateTime() );

        return sysPermissionVO;
    }
}
