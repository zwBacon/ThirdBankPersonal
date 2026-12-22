package com.target.ufs.product.mapper.dict;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.dict.AurumDictType;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AurumDictTypeMapper extends BaseMapper<AurumDictType> {

    @Select("SELECT * FROM aurum_dict_type WHERE  deleted_flag = '0'")
    List<AurumDictType> selectAllEffectiveDictType();

}
