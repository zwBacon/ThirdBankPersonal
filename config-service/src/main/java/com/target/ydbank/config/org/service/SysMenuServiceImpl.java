package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysMenuConvert;
import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuQueryDTO;
import com.target.ydbank.config.org.dto.SysMenuSortDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;
import com.target.ydbank.config.org.entity.SysMenu;
import com.target.ydbank.config.org.enums.MenuBuildStatus;
import com.target.ydbank.config.org.enums.MenuType;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 菜单管理实现。
 * <p>
 * 关键约束：模块创建后不可修改、子菜单模块继承上级、禁止跨模块迁移（R-011）；
 * 删除前校验下级菜单、角色引用与权限资源引用；写操作携带幂等键（R-035）。
 */
@Service
@Slf4j
public class SysMenuServiceImpl implements SysMenuService {

    /** 新增菜单幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_MENU_ADD";

    /** 修改菜单幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_MENU_UPDATE";

    /** 菜单排序幂等业务类型 */
    private static final String BIZ_TYPE_SORT = "CONFIG_MENU_SORT";

    /** 显示隐藏幂等业务类型 */
    private static final String BIZ_TYPE_VISIBLE = "CONFIG_MENU_VISIBLE";

    /** 删除菜单幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "CONFIG_MENU_DELETE";

    /** 新增场景的排他 ID 占位值，主键为正数，不会命中 */
    private static final Long NO_EXCLUDE_ID = 0L;

    /** 默认排序号 */
    private static final int DEFAULT_SORT_NO = 0;

    /** 默认显示 */
    private static final int VISIBLE_YES = 1;

    private final SysMenuMapper sysMenuMapper;

    private final SysMenuConvert sysMenuConvert;

    private final StringRedisTemplate redisTemplate;

    public SysMenuServiceImpl(SysMenuMapper sysMenuMapper, SysMenuConvert sysMenuConvert,
                              StringRedisTemplate redisTemplate) {
        this.sysMenuMapper = sysMenuMapper;
        this.sysMenuConvert = sysMenuConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysMenuAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createMenu(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long menuId, SysMenuUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyMenu(menuId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sort(List<SysMenuSortDTO> items, String idempotentKey) {
        withIdempotent(BIZ_TYPE_SORT, idempotentKey, () -> {
            doSort(items);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeVisible(Long menuId, Integer visible, String idempotentKey) {
        withIdempotent(BIZ_TYPE_VISIBLE, idempotentKey, () -> {
            doChangeVisible(menuId, visible);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long menuId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            doDelete(menuId);
            return null;
        });
    }

    @Override
    public List<SysMenuVO> tree(SysMenuQueryDTO query) {
        List<SysMenu> menus = sysMenuMapper.selectByModuleCode(query.getModuleCode()).stream()
                .filter(menu -> matches(menu, query))
                .toList();
        return buildTree(menus);
    }

    /**
     * 新增菜单：子菜单的归属模块继承上级菜单，禁止跨模块创建（R-011）。
     */
    private Long createMenu(SysMenuAddDTO dto) {
        String moduleCode = resolveModuleCode(dto.getParentId(), dto.getModuleCode());
        if (sysMenuMapper.countByMenuCode(dto.getMenuCode(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.MENU_CODE_DUPLICATED);
        }
        SysMenu entity = sysMenuConvert.toEntity(dto);
        entity.setModuleCode(moduleCode);
        entity.setMenuType(normalizeMenuType(dto.getMenuType()));
        entity.setBuildStatus(normalizeBuildStatus(dto.getBuildStatus()));
        entity.setVisible(dto.getVisible() == null ? VISIBLE_YES : dto.getVisible());
        entity.setSortNo(dto.getSortNo() == null ? DEFAULT_SORT_NO : dto.getSortNo());
        entity.setStatus(OrgStatus.ENABLED.name());
        sysMenuMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 修改菜单：模块固定不可改；上级菜单须同模块且不可为自身或下级（R-011）。
     */
    private void modifyMenu(Long menuId, SysMenuUpdateDTO dto) {
        SysMenu existing = requireMenu(menuId);
        if (StringUtils.hasText(dto.getModuleCode())
                && !Objects.equals(existing.getModuleCode(), dto.getModuleCode())) {
            throw new BizException(ErrorCode.MENU_MODULE_IMMUTABLE);
        }
        validateParent(dto.getParentId(), existing);
        if (sysMenuMapper.countByMenuCode(dto.getMenuCode(), menuId) > 0) {
            throw new BizException(ErrorCode.MENU_CODE_DUPLICATED);
        }
        sysMenuConvert.updateEntity(dto, existing);
        if (StringUtils.hasText(dto.getMenuType())) {
            existing.setMenuType(normalizeMenuType(dto.getMenuType()));
        }
        if (StringUtils.hasText(dto.getBuildStatus())) {
            existing.setBuildStatus(normalizeBuildStatus(dto.getBuildStatus()));
        }
        if (sysMenuMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 批量排序：逐条更新排序号，菜单不存在即报错。
     */
    private void doSort(List<SysMenuSortDTO> items) {
        for (SysMenuSortDTO item : items) {
            SysMenu entity = new SysMenu();
            entity.setId(item.getId());
            entity.setSortNo(item.getSortNo());
            if (sysMenuMapper.updateById(entity) == 0) {
                throw new BizException(ErrorCode.MENU_NOT_FOUND);
            }
        }
    }

    /**
     * 显示或隐藏：仅调整 visible 标记，不影响授权关系。
     */
    private void doChangeVisible(Long menuId, Integer visible) {
        if (visible == null || (visible != 0 && visible != VISIBLE_YES)) {
            throw new BizException(ErrorCode.PARAM_INVALID);
        }
        SysMenu existing = requireMenu(menuId);
        existing.setVisible(visible);
        if (sysMenuMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 删除菜单：存在下级菜单或角色、权限资源引用时拒绝。
     */
    private void doDelete(Long menuId) {
        requireMenu(menuId);
        if (sysMenuMapper.countChildren(menuId) > 0) {
            throw new BizException(ErrorCode.MENU_HAS_CHILDREN);
        }
        if (sysMenuMapper.countRoleReferences(menuId) > 0
                || sysMenuMapper.countPermissionReferences(menuId) > 0) {
            throw new BizException(ErrorCode.MENU_REFERENCED);
        }
        if (sysMenuMapper.deleteById(menuId) == 0) {
            throw new BizException(ErrorCode.MENU_NOT_FOUND);
        }
    }

    /**
     * 解析归属模块：有上级菜单时继承上级模块，无上级时取请求模块。
     */
    private String resolveModuleCode(Long parentId, String requestModuleCode) {
        if (parentId == null) {
            if (!StringUtils.hasText(requestModuleCode)) {
                log.info("resolveModuleCode requestModuleCode is empty:{}", requestModuleCode);
                throw new BizException(ErrorCode.PARAM_MISSING);
            }
            return requestModuleCode.trim().toUpperCase(Locale.ROOT);
        }
        SysMenu parent = sysMenuMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(ErrorCode.MENU_PARENT_INVALID);
        }
        String parentModule = parent.getModuleCode();
        if (StringUtils.hasText(requestModuleCode)
                && !Objects.equals(parentModule, requestModuleCode.trim().toUpperCase(Locale.ROOT))) {
            throw new BizException(ErrorCode.MENU_MODULE_IMMUTABLE);
        }
        return parentModule;
    }

    /**
     * 校验上级菜单：须同模块，且不可为自身或自身下级。
     */
    private void validateParent(Long parentId, SysMenu existing) {
        if (parentId == null) {
            return;
        }
        if (Objects.equals(parentId, existing.getId())) {
            throw new BizException(ErrorCode.MENU_PARENT_INVALID);
        }
        SysMenu parent = sysMenuMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(ErrorCode.MENU_PARENT_INVALID);
        }
        if (!Objects.equals(parent.getModuleCode(), existing.getModuleCode())) {
            throw new BizException(ErrorCode.MENU_MODULE_IMMUTABLE);
        }
        Long cursor = parent.getParentId();
        int guard = 0;
        while (cursor != null && guard++ < 64) {
            if (Objects.equals(cursor, existing.getId())) {
                throw new BizException(ErrorCode.MENU_PARENT_INVALID);
            }
            SysMenu ancestor = sysMenuMapper.selectById(cursor);
            cursor = ancestor == null ? null : ancestor.getParentId();
        }
    }

    private boolean matches(SysMenu menu, SysMenuQueryDTO query) {
        if (StringUtils.hasText(query.getMenuName()) && !menu.getMenuName().contains(query.getMenuName())) {
            return false;
        }
        if (StringUtils.hasText(query.getStatus()) && !query.getStatus().equals(menu.getStatus())) {
            return false;
        }
        return query.getVisible() == null || query.getVisible().equals(menu.getVisible());
    }

    /**
     * 组装菜单树：父节点不在结果集内时作为根节点。
     */
    private List<SysMenuVO> buildTree(List<SysMenu> menus) {
        Map<Long, SysMenuVO> indexed = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            indexed.put(menu.getId(), sysMenuConvert.toVO(menu));
        }
        List<SysMenuVO> roots = new ArrayList<>();
        for (SysMenu menu : menus) {
            SysMenuVO node = indexed.get(menu.getId());
            SysMenuVO parent = menu.getParentId() == null ? null : indexed.get(menu.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    private String normalizeMenuType(String menuType) {
        String value = StringUtils.hasText(menuType) ? menuType.trim().toUpperCase(Locale.ROOT) : MenuType.PAGE.name();
        for (MenuType type : MenuType.values()) {
            if (type.name().equals(value)) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_INVALID);
    }

    private String normalizeBuildStatus(String buildStatus) {
        String value = StringUtils.hasText(buildStatus)
                ? buildStatus.trim().toUpperCase(Locale.ROOT) : MenuBuildStatus.ENABLED.name();
        for (MenuBuildStatus status : MenuBuildStatus.values()) {
            if (status.name().equals(value)) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_INVALID);
    }

    private SysMenu requireMenu(Long menuId) {
        SysMenu menu = menuId == null ? null : sysMenuMapper.selectById(menuId);
        if (menu == null) {
            throw new BizException(ErrorCode.MENU_NOT_FOUND);
        }
        return menu;
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
