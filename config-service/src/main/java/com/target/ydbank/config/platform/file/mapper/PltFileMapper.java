package com.target.ydbank.config.platform.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.platform.file.entity.PltFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 文件数据访问：模块隔离由数据范围拦截器自动追加 module_code 条件。
 */
@Mapper
public interface PltFileMapper extends BaseMapper<PltFile> {

    /** 按文件编码查询本模块文件，用于同名文件版本归并（R-032） */
    @Select("SELECT * FROM plt_file WHERE module_code = #{moduleCode} AND file_code = #{fileCode} "
            + "AND del_flag = 0 ORDER BY id LIMIT 1")
    PltFile selectByFileCode(@Param("moduleCode") String moduleCode, @Param("fileCode") String fileCode);

    /** 按文件编码统计本模块文件数 */
    @Select("SELECT COUNT(1) FROM plt_file WHERE module_code = #{moduleCode} AND file_code = #{fileCode} "
            + "AND del_flag = 0")
    long countByFileCode(@Param("moduleCode") String moduleCode, @Param("fileCode") String fileCode);

    /**
     * 版本递增：以当前版本号做条件更新，保证并发上传时版本号不重复（R-032）。
     */
    @Update("""
            UPDATE plt_file
               SET current_version = #{targetVersion},
                   file_name = #{fileName},
                   file_suffix = #{fileSuffix},
                   mime_type = #{mimeType},
                   size_bytes = #{sizeBytes},
                   storage_bucket = #{storageBucket},
                   storage_path = #{storagePath},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{fileId}
               AND current_version = #{expectedVersion}
               AND del_flag = 0
            """)
    int casUpdateVersion(@Param("fileId") Long fileId, @Param("expectedVersion") Integer expectedVersion,
                         @Param("targetVersion") Integer targetVersion, @Param("fileName") String fileName,
                         @Param("fileSuffix") String fileSuffix, @Param("mimeType") String mimeType,
                         @Param("sizeBytes") Long sizeBytes, @Param("storageBucket") String storageBucket,
                         @Param("storagePath") String storagePath, @Param("operatorId") Long operatorId);

    /** 查询本模块文件版本号清单 */
    @Select("SELECT current_version FROM plt_file WHERE module_code = #{moduleCode} AND file_code = #{fileCode} "
            + "AND del_flag = 0")
    List<Integer> selectVersionsByFileCode(@Param("moduleCode") String moduleCode,
                                           @Param("fileCode") String fileCode);
}
