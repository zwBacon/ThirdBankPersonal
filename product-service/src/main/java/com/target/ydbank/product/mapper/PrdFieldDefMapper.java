package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.dto.FieldDefVersionVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 产品字段定义数据访问：字段定义按版本整体留存，版本内字段读写与版本清单查询。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdFieldDefMapper extends BaseMapper<PrdFieldDef> {

    /**
     * 统计指定版本内的字段编码数量，用于新增前的同版本唯一校验。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_field_def
             WHERE prod_type_id = #{prodTypeId}
               AND def_version = #{defVersion}
               AND field_code = #{fieldCode}
               AND del_flag = 0
            """)
    long countByFieldCode(@Param("prodTypeId") Long prodTypeId,
                          @Param("defVersion") Integer defVersion,
                          @Param("fieldCode") String fieldCode);

    /**
     * 查询指定版本的全部字段定义，按阶段、排序号升序。
     */
    @Select("""
            SELECT * FROM prd_field_def
             WHERE prod_type_id = #{prodTypeId}
               AND def_version = #{defVersion}
               AND del_flag = 0
             ORDER BY stage, sort_no, id
            """)
    List<PrdFieldDef> selectByTypeAndVersion(@Param("prodTypeId") Long prodTypeId,
                                            @Param("defVersion") Integer defVersion);

    /**
     * 查询指定产品类型最新版本的字段定义，按阶段、排序号升序。
     */
    @Select("""
            SELECT * FROM prd_field_def
             WHERE prod_type_id = #{prodTypeId}
               AND del_flag = 0
               AND def_version = (SELECT MAX(def_version) FROM prd_field_def
                                   WHERE prod_type_id = #{prodTypeId} AND del_flag = 0)
             ORDER BY stage, sort_no, id
            """)
    List<PrdFieldDef> selectLatestByType(@Param("prodTypeId") Long prodTypeId);

    /**
     * 查询指定产品类型已存在的版本清单及每版字段数量，版本号倒序。
     */
    @Select("""
            SELECT def_version AS defVersion, COUNT(1) AS fieldCount
              FROM prd_field_def
             WHERE prod_type_id = #{prodTypeId}
               AND del_flag = 0
             GROUP BY def_version
             ORDER BY def_version DESC
            """)
    List<FieldDefVersionVO> selectVersionStats(@Param("prodTypeId") Long prodTypeId);
}
