package com.target.ydbank.config.platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.entity.PltDictType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 字典类型数据访问：模块隔离由数据范围拦截器自动追加 module_code 条件。
 */
@Mapper
public interface PltDictTypeMapper extends BaseMapper<PltDictType> {

    /** 统计同模块内字典类型编码数，新增时 excludeId 传 0 */
    @Select("SELECT COUNT(1) FROM plt_dict_type WHERE module_code = #{moduleCode} "
            + "AND dict_type_code = #{dictTypeCode} AND del_flag = 0 AND id <> #{excludeId}")
    long countByCode(@Param("moduleCode") String moduleCode, @Param("dictTypeCode") String dictTypeCode,
                     @Param("excludeId") Long excludeId);

    /**
     * 查询全部全局字典类型，供业务模块只读引用；调用方需显式旁路模块隔离。
     */
    @Select("SELECT * FROM plt_dict_type WHERE global_flag = 1 AND del_flag = 0 ORDER BY dict_type_code")
    List<PltDictType> selectGlobalTypes();
}
