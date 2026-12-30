package com.target.ydbank.config.org.mapper;

import com.target.ydbank.config.org.dto.SysOrgReferenceItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 机构引用关系查询：部门与用户同处配置库，可本地只读查询；产品库独立，见服务层说明。
 * <p>
 * 依据《配置中心 · 组织结构》8.1：停用机构前其下部门与岗位必须先行停用；
 * 已被部门、用户或产品引用的机构不可删除（R-004）。
 */
@Mapper
public interface OrgReferenceMapper {

    /** 统计机构下启用中的部门数 */
    @Select("SELECT COUNT(1) FROM sys_dept WHERE org_id = #{orgId} AND status = 'ENABLED' AND del_flag = 0")
    long countEnabledDepts(@Param("orgId") Long orgId);

    /** 统计机构下启用中的岗位数 */
    @Select("SELECT COUNT(1) FROM sys_position WHERE org_id = #{orgId} AND status = 'ENABLED' AND del_flag = 0")
    long countEnabledPositions(@Param("orgId") Long orgId);

    /** 统计引用该机构的部门数（含停用） */
    @Select("SELECT COUNT(1) FROM sys_dept WHERE org_id = #{orgId} AND del_flag = 0")
    long countDepts(@Param("orgId") Long orgId);

    /** 统计引用该机构的用户数（含停用） */
    @Select("SELECT COUNT(1) FROM sys_user WHERE org_id = #{orgId} AND del_flag = 0")
    long countUsers(@Param("orgId") Long orgId);

    /** 查询引用该机构的部门 */
    @Select("""
            SELECT id AS ref_id, dept_code AS ref_code, dept_name AS ref_name, status
              FROM sys_dept
             WHERE org_id = #{orgId} AND del_flag = 0
             ORDER BY sort_no, id
            """)
    List<SysOrgReferenceItemVO> selectDepts(@Param("orgId") Long orgId);

    /** 查询引用该机构的用户 */
    @Select("""
            SELECT id AS ref_id, username AS ref_code, real_name AS ref_name, status
              FROM sys_user
             WHERE org_id = #{orgId} AND del_flag = 0
             ORDER BY id
            """)
    List<SysOrgReferenceItemVO> selectUsers(@Param("orgId") Long orgId);
}
