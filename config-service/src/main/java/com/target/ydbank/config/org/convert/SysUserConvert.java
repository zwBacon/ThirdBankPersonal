package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.dto.SysUserUpdateDTO;
import com.target.ydbank.config.org.dto.SysUserVO;
import com.target.ydbank.config.org.entity.SysUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 用户对象转换。
 * <p>
 * 密码、状态、首登标志、超级管理员标志与岗位角色由服务层统一赋值，转换时忽略；
 * 附加角色单独落库；视图中的机构、部门、岗位与角色名称由服务层批量回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysUserConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "roleId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "firstLoginFlag", ignore = true)
    @Mapping(target = "superAdminFlag", ignore = true)
    SysUser toEntity(SysUserAddDTO dto);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "roleId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "firstLoginFlag", ignore = true)
    @Mapping(target = "superAdminFlag", ignore = true)
    void updateEntity(SysUserUpdateDTO dto, @MappingTarget SysUser entity);

    @Mapping(target = "orgName", ignore = true)
    @Mapping(target = "deptName", ignore = true)
    @Mapping(target = "positionName", ignore = true)
    @Mapping(target = "roleName", ignore = true)
    @Mapping(target = "extraRoleIds", ignore = true)
    @Mapping(target = "extraRoleNames", ignore = true)
    SysUserVO toVO(SysUser entity);
}
