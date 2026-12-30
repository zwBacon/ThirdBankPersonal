package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.dto.CatalogVO;
import com.target.ydbank.product.entity.PrdCatalog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 产品目录对象转换：层级、层级路径与状态由服务层赋值，转换时忽略。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CatalogConvert {

    /**
     * 新增请求转实体。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "catalogPath", ignore = true)
    @Mapping(target = "catalogLevel", ignore = true)
    @Mapping(target = "status", ignore = true)
    PrdCatalog toEntity(CatalogAddDTO dto);

    /**
     * 修改请求合并到实体：目录编码与上级目录不可修改。
     */
    @Mapping(target = "catalogCode", ignore = true)
    @Mapping(target = "parentId", ignore = true)
    @Mapping(target = "catalogPath", ignore = true)
    @Mapping(target = "catalogLevel", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(CatalogUpdateDTO dto, @MappingTarget PrdCatalog entity);

    /**
     * 实体转视图对象。
     */
    CatalogVO toVO(PrdCatalog entity);
}
