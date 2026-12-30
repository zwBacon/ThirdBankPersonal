package com.target.ydbank.config.platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.entity.PltParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 参数数据访问：参数键不可改、值可改，变更留审计。
 */
@Mapper
public interface PltParamMapper extends BaseMapper<PltParam> {

    /**
     * 更新参数值：以版本号做条件更新，并记录操作人与时间。
     */
    @Update("""
            UPDATE plt_param
               SET param_value = #{paramValue},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{paramId}
               AND version = #{version}
               AND del_flag = 0
            """)
    int updateValue(@Param("paramId") Long paramId, @Param("paramValue") String paramValue,
                    @Param("version") Integer version, @Param("operatorId") Long operatorId);
}
