package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.dto.ProdTypeVO;
import com.target.ydbank.product.entity.PrdType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 产品类型对象转换。
 * <p>
 * 版本游标、状态与审计字段由服务层赋值，转换时忽略；
 * 修改场景显式忽略 {@code prodTypeCode} 与 {@code category}，二者创建后不可修改。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProdTypeConvert {

    /**
     * 新增请求转实体：id、版本游标、状态与审计字段由服务层赋值。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "fieldVersion", ignore = true)
    @Mapping(target = "status", ignore = true)
    PrdType toEntity(ProdTypeAddDTO dto);

    /**
     * 修改请求合并到实体：编码与产品大类不可修改，状态与版本游标不在此处理。
     */
    @Mapping(target = "prodTypeCode", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "fieldVersion", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(ProdTypeUpdateDTO dto, @MappingTarget PrdType entity);

    /**
     * 实体转视图对象。
     */
    ProdTypeVO toVO(PrdType entity);
}
