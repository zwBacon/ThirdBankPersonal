package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductVO;
import com.target.ydbank.product.entity.PrdProduct;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 产品对象转换。
 * <p>
 * 产品状态、字段定义版本、产品类型编码快照、归属用户与审计字段由服务层赋值，转换时忽略；
 * 台账附加信息（类型名称、目录名称、审批实例与可执行动作）由服务层回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProductConvert {

    /**
     * 保存请求转实体：主键、状态、版本快照与归属用户由服务层赋值。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "prodStatus", ignore = true)
    @Mapping(target = "fieldVersion", ignore = true)
    @Mapping(target = "prodTypeCode", ignore = true)
    @Mapping(target = "issueCompleteFlag", ignore = true)
    @Mapping(target = "shelfStatus", ignore = true)
    @Mapping(target = "ownerUserId", ignore = true)
    PrdProduct toEntity(ProductSaveDTO dto);

    /**
     * 保存请求合并到实体：产品类型与状态、版本快照、归属用户不随保存请求变化。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "prodTypeId", ignore = true)
    @Mapping(target = "prodTypeCode", ignore = true)
    @Mapping(target = "prodStatus", ignore = true)
    @Mapping(target = "fieldVersion", ignore = true)
    @Mapping(target = "issueCompleteFlag", ignore = true)
    @Mapping(target = "shelfStatus", ignore = true)
    @Mapping(target = "ownerUserId", ignore = true)
    @Mapping(target = "declareSubmitTime", ignore = true)
    @Mapping(target = "valueDate", ignore = true)
    @Mapping(target = "maturityDate", ignore = true)
    void updateEntity(ProductSaveDTO dto, @MappingTarget PrdProduct entity);

    /**
     * 实体转列表视图对象。
     */
    ProductVO toVO(PrdProduct entity);
}
