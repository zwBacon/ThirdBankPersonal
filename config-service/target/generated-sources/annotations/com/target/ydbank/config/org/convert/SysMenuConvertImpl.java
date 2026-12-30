package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;
import com.target.ydbank.config.org.entity.SysMenu;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysMenuConvertImpl implements SysMenuConvert {

    @Override
    public SysMenu toEntity(SysMenuAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysMenu sysMenu = new SysMenu();

        sysMenu.setParentId( dto.getParentId() );
        sysMenu.setMenuCode( dto.getMenuCode() );
        sysMenu.setMenuName( dto.getMenuName() );
        sysMenu.setMenuType( dto.getMenuType() );
        sysMenu.setRoutePath( dto.getRoutePath() );
        sysMenu.setComponent( dto.getComponent() );
        sysMenu.setIcon( dto.getIcon() );
        sysMenu.setVisible( dto.getVisible() );
        sysMenu.setBuildStatus( dto.getBuildStatus() );
        sysMenu.setSortNo( dto.getSortNo() );
        sysMenu.setRemark( dto.getRemark() );

        return sysMenu;
    }

    @Override
    public void updateEntity(SysMenuUpdateDTO dto, SysMenu entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setParentId( dto.getParentId() );
        entity.setMenuCode( dto.getMenuCode() );
        entity.setMenuName( dto.getMenuName() );
        entity.setMenuType( dto.getMenuType() );
        entity.setRoutePath( dto.getRoutePath() );
        entity.setComponent( dto.getComponent() );
        entity.setIcon( dto.getIcon() );
        entity.setVisible( dto.getVisible() );
        entity.setBuildStatus( dto.getBuildStatus() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysMenuVO toVO(SysMenu entity) {
        if ( entity == null ) {
            return null;
        }

        SysMenuVO sysMenuVO = new SysMenuVO();

        sysMenuVO.setId( entity.getId() );
        sysMenuVO.setModuleCode( entity.getModuleCode() );
        sysMenuVO.setParentId( entity.getParentId() );
        sysMenuVO.setMenuCode( entity.getMenuCode() );
        sysMenuVO.setMenuName( entity.getMenuName() );
        sysMenuVO.setMenuType( entity.getMenuType() );
        sysMenuVO.setRoutePath( entity.getRoutePath() );
        sysMenuVO.setComponent( entity.getComponent() );
        sysMenuVO.setIcon( entity.getIcon() );
        sysMenuVO.setVisible( entity.getVisible() );
        sysMenuVO.setBuildStatus( entity.getBuildStatus() );
        sysMenuVO.setSortNo( entity.getSortNo() );
        sysMenuVO.setStatus( entity.getStatus() );
        sysMenuVO.setRemark( entity.getRemark() );
        sysMenuVO.setCreateTime( entity.getCreateTime() );
        sysMenuVO.setUpdateTime( entity.getUpdateTime() );

        return sysMenuVO;
    }
}
