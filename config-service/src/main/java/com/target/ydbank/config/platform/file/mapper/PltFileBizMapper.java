package com.target.ydbank.config.platform.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.file.entity.PltFileBiz;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文件业务关联数据访问：被业务引用的文件不可删除。
 */
@Mapper
public interface PltFileBizMapper extends BaseMapper<PltFileBiz> {

    /** 统计文件被业务引用的关联数 */
    @Select("SELECT COUNT(1) FROM plt_file_biz WHERE file_id = #{fileId} AND ref_flag = 1 AND del_flag = 0")
    long countReferences(@Param("fileId") Long fileId);

    /** 查询文件的业务关联 */
    @Select("SELECT * FROM plt_file_biz WHERE file_id = #{fileId} AND del_flag = 0 ORDER BY id")
    List<PltFileBiz> selectByFileId(@Param("fileId") Long fileId);

    /** 按业务归属查询文件关联 */
    @Select("SELECT * FROM plt_file_biz WHERE biz_type = #{bizType} AND biz_id = #{bizId} AND del_flag = 0 "
            + "ORDER BY id")
    List<PltFileBiz> selectByBiz(@Param("bizType") String bizType, @Param("bizId") String bizId);
}
