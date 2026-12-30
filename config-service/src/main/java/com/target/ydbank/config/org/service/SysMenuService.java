package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuQueryDTO;
import com.target.ydbank.config.org.dto.SysMenuSortDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;

import java.util.List;

/**
 * 菜单管理：新增、修改、排序、显示与隐藏、删除、按模块查看菜单树。
 * <p>
 * 依据《菜单与权限》9.1、R-011：菜单归属模块固定、禁止跨模块迁移；
 * 未启用功能的菜单保留注册并标记建设状态；删除菜单前须解除角色引用。
 */
public interface SysMenuService {

    /**
     * 新增菜单：子菜单的归属模块由上级菜单确定。
     *
     * @return 新菜单 ID
     */
    Long add(SysMenuAddDTO dto, String idempotentKey);

    /**
     * 修改菜单：归属模块不可修改（R-011）。
     */
    void update(Long menuId, SysMenuUpdateDTO dto, String idempotentKey);

    /**
     * 批量调整同级菜单排序号。
     */
    void sort(List<SysMenuSortDTO> items, String idempotentKey);

    /**
     * 显示或隐藏菜单。
     */
    void changeVisible(Long menuId, Integer visible, String idempotentKey);

    /**
     * 删除菜单：存在下级菜单或角色引用、权限资源引用时拒绝。
     */
    void delete(Long menuId, String idempotentKey);

    /**
     * 按模块查看菜单树，含建设中菜单。
     */
    List<SysMenuVO> tree(SysMenuQueryDTO query);
}
