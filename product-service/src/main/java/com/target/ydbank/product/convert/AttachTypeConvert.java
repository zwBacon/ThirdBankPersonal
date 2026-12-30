package com.target.ydbank.product.convert;

import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.dto.AttachTypeVO;
import com.target.ydbank.product.entity.PrdAttachType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * 产品附件类型对象转换。
 * <p>
 * 状态与审计字段由服务层赋值；修改场景显式忽略 {@code attachCode}，
 * 附件编码被生成明细快照引用，创建后不可修改。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AttachTypeConvert {

    /**
     * 新增请求转实体：id、状态与审计字段由服务层赋值。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    PrdAttachType toEntity(AttachTypeAddDTO dto);

    /**
     * 修改请求合并到实体：附件编码与所属产品类型不可修改。
     */
    @Mapping(target = "attachCode", ignore = true)
    @Mapping(target = "prodTypeId", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(AttachTypeUpdateDTO dto, @MappingTarget PrdAttachType entity);

    /**
     * 实体转视图对象。
     */
    AttachTypeVO toVO(PrdAttachType entity);
}
