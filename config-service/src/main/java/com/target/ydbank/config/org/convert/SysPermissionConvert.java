package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysPermissionVO;
import com.target.ydbank.config.org.entity.SysPermission;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 权限资源对象转换：所属页面名称由服务层回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysPermissionConvert {

    @Mapping(target = "menuName", ignore = true)
    SysPermissionVO toVO(SysPermission entity);
}
