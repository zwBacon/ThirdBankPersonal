package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.dto.SysOrgVO;
import com.target.ydbank.config.org.entity.SysOrg;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 机构对象转换。
 * <p>
 * 审计字段、层级路径与状态由服务层统一赋值，转换时忽略；
 * 修改场景显式忽略 {@code orgCode}，机构代码创建后不可修改（R-001）。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysOrgConvert {

    /**
     * 新增请求转实体：id、层级、状态与审计字段由服务层赋值。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orgPath", ignore = true)
    @Mapping(target = "orgLevel", ignore = true)
    @Mapping(target = "status", ignore = true)
    SysOrg toEntity(SysOrgAddDTO dto);

    /**
     * 修改请求合并到实体：机构代码、层级路径、状态与乐观锁版本之外的身份信息不覆盖。
     */
    @Mapping(target = "orgCode", ignore = true)
    @Mapping(target = "orgPath", ignore = true)
    @Mapping(target = "orgLevel", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(SysOrgUpdateDTO dto, @MappingTarget SysOrg entity);

    /**
     * 实体转视图对象，下级机构由服务层按树形组装。
     */
    @Mapping(target = "parentName", ignore = true)
    @Mapping(target = "children", ignore = true)
    SysOrgVO toVO(SysOrg entity);
}
