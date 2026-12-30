package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgQueryDTO;
import com.target.ydbank.config.org.dto.SysOrgReferenceVO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.dto.SysOrgVO;

import java.util.List;

/**
 * 机构管理：新增、修改、停用与启用、删除、查询（内部树形、外部列表）、查看引用关系。
 * <p>
 * 依据《配置中心 · 组织结构》8.1、《附录 C》R-001、R-004、R-034、R-035。
 */
public interface SysOrgService {

    /**
     * 新增机构：机构代码全局唯一（R-001），层级与路径自动计算。
     *
     * @return 新机构 ID
     */
    Long add(SysOrgAddDTO dto, String idempotentKey);

    /**
     * 修改机构：机构代码字段忽略更新，上级机构调整时同步刷新下级机构层级。
     */
    void update(Long orgId, SysOrgUpdateDTO dto, String idempotentKey);

    /**
     * 启用机构，状态流转使用条件更新，并发冲突返回冲突码。
     */
    void enable(Long orgId, String idempotentKey);

    /**
     * 停用机构：其下部门与岗位必须先行停用（R-004），状态流转使用条件更新。
     */
    void disable(Long orgId, String idempotentKey);

    /**
     * 删除机构：已被部门、用户或产品引用时拒绝删除，仅可停用（R-004）；删除为逻辑删除。
     */
    void delete(Long orgId, String idempotentKey);

    /**
     * 查询机构详情。
     */
    SysOrgVO get(Long orgId);

    /**
     * 查询内部机构树，可按根机构递归查询。
     */
    List<SysOrgVO> tree(SysOrgQueryDTO query);

    /**
     * 查询外部机构列表（平铺分页）。
     */
    Page<SysOrgVO> pageExternal(SysOrgQueryDTO query);

    /**
     * 查看引用关系：部门、用户与产品。
     */
    SysOrgReferenceVO references(Long orgId);
}
