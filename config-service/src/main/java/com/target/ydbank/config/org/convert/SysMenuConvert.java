package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;
import com.target.ydbank.config.org.entity.SysMenu;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 菜单对象转换：主键、归属模块与状态由服务层统一赋值，转换时忽略。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysMenuConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "moduleCode", ignore = true)
    @Mapping(target = "status", ignore = true)
    SysMenu toEntity(SysMenuAddDTO dto);

    @Mapping(target = "moduleCode", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(SysMenuUpdateDTO dto, @MappingTarget SysMenu entity);

    @Mapping(target = "children", ignore = true)
    SysMenuVO toVO(SysMenu entity);
}
