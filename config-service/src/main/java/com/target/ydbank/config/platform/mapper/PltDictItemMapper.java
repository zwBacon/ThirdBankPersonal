package com.target.ydbank.config.platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.entity.PltDictItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 字典项数据访问：字典项不可删除，仅可停用（R-020）。
 */
@Mapper
public interface PltDictItemMapper extends BaseMapper<PltDictItem> {

    /** 统计同一字典下字典项编码数，新增时 excludeId 传 0 */
    @Select("SELECT COUNT(1) FROM plt_dict_item WHERE dict_type_id = #{dictTypeId} "
            + "AND item_code = #{itemCode} AND del_flag = 0 AND id <> #{excludeId}")
    long countByItemCode(@Param("dictTypeId") Long dictTypeId, @Param("itemCode") String itemCode,
                         @Param("excludeId") Long excludeId);

    /** 启用/停用字典项，条件更新 */
    @Update("""
            UPDATE plt_dict_item
               SET enabled_flag = #{targetFlag},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{itemId}
               AND enabled_flag = #{expectedFlag}
               AND del_flag = 0
            """)
    int casUpdateEnabled(@Param("itemId") Long itemId, @Param("expectedFlag") Integer expectedFlag,
                         @Param("targetFlag") Integer targetFlag, @Param("operatorId") Long operatorId);
}
