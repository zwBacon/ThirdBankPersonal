package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptQueryDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.dto.SysDeptVO;

/**
 * 部门管理：新增、修改、停用与启用、删除、按机构筛选查询。
 * <p>
 * 依据《配置中心 · 组织结构》8.2、《附录 C》R-002、R-004、R-034、R-035。
 */
public interface SysDeptService {

    /**
     * 新增部门：仅内部机构可建部门，同机构下部门名称唯一（R-002）。
     *
     * @return 新部门 ID
     */
    Long add(SysDeptAddDTO dto, String idempotentKey);

    /**
     * 修改部门：机构调整时同步刷新其下岗位的所属机构。
     */
    void update(Long deptId, SysDeptUpdateDTO dto, String idempotentKey);

    /**
     * 启用部门，状态流转使用条件更新。
     */
    void enable(Long deptId, String idempotentKey);

    /**
     * 停用部门，状态流转使用条件更新。
     */
    void disable(Long deptId, String idempotentKey);

    /**
     * 删除部门：被岗位或用户引用时拒绝删除，仅可停用（R-004）；删除为逻辑删除。
     */
    void delete(Long deptId, String idempotentKey);

    /**
     * 查询部门详情。
     */
    SysDeptVO get(Long deptId);

    /**
     * 按机构筛选查询部门列表。
     */
    Page<SysDeptVO> page(SysDeptQueryDTO query);
}
