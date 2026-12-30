package com.target.ydbank.config.platform.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.file.entity.PltFileVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文件版本数据访问：历史版本只增不改，用于版本查看与追溯（R-032）。
 */
@Mapper
public interface PltFileVersionMapper extends BaseMapper<PltFileVersion> {

    /** 查询文件的全部版本，按版本号倒序 */
    @Select("SELECT * FROM plt_file_version WHERE file_id = #{fileId} AND del_flag = 0 "
            + "ORDER BY version_no DESC")
    List<PltFileVersion> selectByFileId(@Param("fileId") Long fileId);

    /** 查询指定版本 */
    @Select("SELECT * FROM plt_file_version WHERE file_id = #{fileId} AND version_no = #{versionNo} "
            + "AND del_flag = 0")
    PltFileVersion selectByVersion(@Param("fileId") Long fileId, @Param("versionNo") Integer versionNo);
}
