package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPositionVO;
import com.target.ydbank.config.org.entity.SysPosition;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 岗位对象转换。
 * <p>
 * 所属机构由部门带出、状态由服务层赋值，转换时忽略；视图中的机构、部门与角色名称由服务层批量回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysPositionConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orgId", ignore = true)
    @Mapping(target = "status", ignore = true)
    SysPosition toEntity(SysPositionAddDTO dto);

    @Mapping(target = "orgId", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(SysPositionUpdateDTO dto, @MappingTarget SysPosition entity);

    @Mapping(target = "orgName", ignore = true)
    @Mapping(target = "deptName", ignore = true)
    @Mapping(target = "roleCode", ignore = true)
    @Mapping(target = "roleName", ignore = true)
    SysPositionVO toVO(SysPosition entity);
}
