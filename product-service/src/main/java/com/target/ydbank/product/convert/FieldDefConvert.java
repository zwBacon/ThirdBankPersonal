package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 产品字段定义对象转换。
 * <p>
 * 版本号、状态与审计字段由服务层赋值；修改场景显式忽略 {@code fieldCode}，
 * 字段编码是产品要素取值键，创建后不可修改。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FieldDefConvert {

    /**
     * 新增请求转实体：id、版本号、状态与审计字段由服务层赋值。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "defVersion", ignore = true)
    @Mapping(target = "status", ignore = true)
    PrdFieldDef toEntity(FieldDefAddDTO dto);

    /**
     * 修改请求合并到实体：字段编码不可修改，版本号与状态不在此处理。
     */
    @Mapping(target = "fieldCode", ignore = true)
    @Mapping(target = "prodTypeId", ignore = true)
    @Mapping(target = "defVersion", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(FieldDefUpdateDTO dto, @MappingTarget PrdFieldDef entity);

    /**
     * 实体转视图对象。
     */
    FieldDefVO toVO(PrdFieldDef entity);
}
