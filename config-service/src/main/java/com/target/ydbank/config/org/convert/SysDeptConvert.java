package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.dto.SysDeptVO;
import com.target.ydbank.config.org.entity.SysDept;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 部门对象转换。
 * <p>
 * 审计字段与状态由服务层统一赋值；视图中的机构名称由服务层批量回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysDeptConvert {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    SysDept toEntity(SysDeptAddDTO dto);

    @Mapping(target = "status", ignore = true)
    void updateEntity(SysDeptUpdateDTO dto, @MappingTarget SysDept entity);

    @Mapping(target = "orgName", ignore = true)
    SysDeptVO toVO(SysDept entity);
}
