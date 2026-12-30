package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleDetailVO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.dto.SysRoleVO;
import com.target.ydbank.config.org.entity.SysRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 角色对象转换。
 * <p>
 * 角色编码创建后不可修改，修改场景显式忽略；三部分授权信息由服务层查询后装配。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysRoleConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roleType", ignore = true)
    @Mapping(target = "superAdminFlag", ignore = true)
    @Mapping(target = "status", ignore = true)
    SysRole toEntity(SysRoleAddDTO dto);

    @Mapping(target = "roleCode", ignore = true)
    @Mapping(target = "roleType", ignore = true)
    @Mapping(target = "superAdminFlag", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(SysRoleUpdateDTO dto, @MappingTarget SysRole entity);

    SysRoleVO toVO(SysRole entity);

    @Mapping(target = "menuIds", ignore = true)
    @Mapping(target = "permissionCodes", ignore = true)
    @Mapping(target = "moduleCodes", ignore = true)
    SysRoleDetailVO toDetailVO(SysRole entity);
}
