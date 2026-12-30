package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionQueryDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPositionVO;

/**
 * 岗位管理：新增、修改、停用与启用、删除、按机构与部门组合筛选。
 * <p>
 * 依据《配置中心 · 组织结构》8.3、《附录 C》R-003、R-004、R-034、R-035。
 */
public interface SysPositionService {

    /**
     * 新增岗位：必须绑定岗位角色，同部门下岗位名称唯一（R-003），所属机构由部门带出。
     *
     * @return 新岗位 ID
     */
    Long add(SysPositionAddDTO dto, String idempotentKey);

    /**
     * 修改岗位：所属机构随所属部门带出，角色必须存在。
     */
    void update(Long positionId, SysPositionUpdateDTO dto, String idempotentKey);

    /**
     * 启用岗位，状态流转使用条件更新。
     */
    void enable(Long positionId, String idempotentKey);

    /**
     * 停用岗位，状态流转使用条件更新。
     */
    void disable(Long positionId, String idempotentKey);

    /**
     * 删除岗位：被用户引用时拒绝删除，仅可停用（R-004）；删除为逻辑删除。
     */
    void delete(Long positionId, String idempotentKey);

    /**
     * 查询岗位详情。
     */
    SysPositionVO get(Long positionId);

    /**
     * 按机构与部门组合筛选查询岗位列表。
     */
    Page<SysPositionVO> page(SysPositionQueryDTO query);
}
