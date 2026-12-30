package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.dto.SysUserQueryDTO;
import com.target.ydbank.config.org.dto.SysUserUpdateDTO;
import com.target.ydbank.config.org.dto.SysUserVO;

/**
 * 用户管理：新增、修改、停用与启用、重置密码、查询、离岗交接检查。
 * <p>
 * 依据《配置中心 · 组织结构》8.5、《附录 C》R-005、R-007、R-008：
 * 非超管仅可新增同机构同部门用户；密码只能重置为初始口令并置首登标志；停用前须完成在途审批任务交接。
 */
public interface SysUserService {

    /**
     * 新增用户：四要素齐全（机构、部门、岗位、岗位角色），岗位角色由岗位自动带出。
     *
     * @return 新用户 ID
     */
    Long add(SysUserAddDTO dto, String idempotentKey);

    /**
     * 修改用户：基本信息、所属岗位与附加角色，密码不在此处理。
     */
    void update(Long userId, SysUserUpdateDTO dto, String idempotentKey);

    /**
     * 启用用户，状态流转使用条件更新。
     */
    void enable(Long userId, String idempotentKey);

    /**
     * 停用用户：停用即禁止登录；存在在途审批任务时拒绝停用（R-008）。
     */
    void disable(Long userId, String idempotentKey);

    /**
     * 重置密码：只能重置为初始口令并置首登标志（R-007）。
     */
    void resetPassword(Long userId, String idempotentKey);

    /**
     * 查询用户详情，含附加角色；密码不可回显。
     */
    SysUserVO get(Long userId);

    /**
     * 分页查询用户列表。
     */
    Page<SysUserVO> page(SysUserQueryDTO query);

    /**
     * 统计用户待交接的在途审批任务数，用于停用前的离岗交接提示。
     */
    long countPendingApprovalTasks(Long userId);
}
