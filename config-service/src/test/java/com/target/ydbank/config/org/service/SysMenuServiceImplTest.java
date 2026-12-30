package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysMenuConvert;
import com.target.ydbank.config.org.dto.SysMenuAddDTO;
import com.target.ydbank.config.org.dto.SysMenuQueryDTO;
import com.target.ydbank.config.org.dto.SysMenuSortDTO;
import com.target.ydbank.config.org.dto.SysMenuUpdateDTO;
import com.target.ydbank.config.org.dto.SysMenuVO;
import com.target.ydbank.config.org.entity.SysMenu;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 菜单管理单元测试，覆盖 R-011（归属模块固定、禁止跨模块迁移）、
 * 删除前须解除引用、按模块查看菜单树。
 */
@ExtendWith(MockitoExtension.class)
class SysMenuServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-menu-001";

    private static final String MODULE_CONFIG = "CONFIG";

    private static final Long PARENT_ID = 3004L;

    private static final Long MENU_ID = 3006L;

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysMenuConvert sysMenuConvert = Mappers.getMapper(SysMenuConvert.class);

    private SysMenuServiceImpl sysMenuService;

    @BeforeEach
    void setUp() {
        sysMenuService = new SysMenuServiceImpl(sysMenuMapper, sysMenuConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("R-011 新增子菜单：归属模块继承上级菜单，忽略请求模块")
    void addChildMenuShouldInheritParentModule() {
        when(sysMenuMapper.selectById(PARENT_ID)).thenReturn(menu(PARENT_ID, null, "机构管理"));
        when(sysMenuMapper.countByMenuCode("ORG_LIST", 0L)).thenReturn(0L);

        SysMenuAddDTO dto = menuAddDTO("ORG_LIST", PARENT_ID, MODULE_CONFIG);
        sysMenuService.add(dto, IDEMPOTENT_KEY);

        ArgumentCaptor<SysMenu> captor = ArgumentCaptor.forClass(SysMenu.class);
        verify(sysMenuMapper).insert(captor.capture());
        SysMenu saved = captor.getValue();
        assertEquals(MODULE_CONFIG, saved.getModuleCode());
        assertEquals(PARENT_ID, saved.getParentId());
        assertEquals(1, saved.getVisible().intValue());
        assertEquals(0, saved.getSortNo().intValue());
        assertEquals(OrgStatus.ENABLED.name(), saved.getStatus());
        assertEquals("ENABLED", saved.getBuildStatus());
    }

    @Test
    @DisplayName("R-011 新增子菜单：请求模块与上级菜单不一致时拒绝跨模块创建")
    void addChildMenuShouldRejectCrossModule() {
        when(sysMenuMapper.selectById(PARENT_ID)).thenReturn(menu(PARENT_ID, null, "机构管理"));

        SysMenuAddDTO dto = menuAddDTO("ORG_LIST", PARENT_ID, "PRODUCT");

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.add(dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_MODULE_IMMUTABLE.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).insert(any(SysMenu.class));
    }

    @Test
    @DisplayName("R-011 修改菜单：归属模块不可修改")
    void updateMenuShouldRejectModuleChange() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));

        SysMenuUpdateDTO dto = menuUpdateDTO("PRODUCT");

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.update(MENU_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_MODULE_IMMUTABLE.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).updateById(any(SysMenu.class));
    }

    @Test
    @DisplayName("R-011 修改菜单：上级菜单不可为自身")
    void updateMenuShouldRejectSelfParent() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));

        SysMenuUpdateDTO dto = menuUpdateDTO(MODULE_CONFIG);
        dto.setParentId(MENU_ID);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.update(MENU_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_PARENT_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("新增顶级菜单：缺少模块编码时拒绝")
    void addRootMenuShouldRequireModule() {
        SysMenuAddDTO dto = menuAddDTO("ROOT", null, null);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.add(dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_MISSING.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).insert(any(SysMenu.class));
    }

    @Test
    @DisplayName("新增菜单：菜单编码重复时拒绝")
    void addMenuShouldRejectDuplicatedCode() {
        when(sysMenuMapper.selectById(PARENT_ID)).thenReturn(menu(PARENT_ID, null, "机构管理"));
        when(sysMenuMapper.countByMenuCode("ORG_LIST", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.add(menuAddDTO("ORG_LIST", PARENT_ID, MODULE_CONFIG), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_CODE_DUPLICATED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("删除菜单：存在下级菜单时拒绝")
    void deleteShouldRejectWhenChildrenExist() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));
        when(sysMenuMapper.countChildren(MENU_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.delete(MENU_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_HAS_CHILDREN.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("删除菜单：存在角色引用时拒绝，须先解除引用")
    void deleteShouldRejectWhenReferencedByRole() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));
        when(sysMenuMapper.countChildren(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.countRoleReferences(MENU_ID)).thenReturn(2L);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.delete(MENU_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_REFERENCED.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("删除菜单：存在权限资源引用时拒绝")
    void deleteShouldRejectWhenReferencedByPermission() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));
        when(sysMenuMapper.countChildren(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.countRoleReferences(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.countPermissionReferences(MENU_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.delete(MENU_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_REFERENCED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("删除菜单：无引用时逻辑删除")
    void deleteShouldLogicDeleteWhenNoReference() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));
        when(sysMenuMapper.countChildren(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.countRoleReferences(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.countPermissionReferences(MENU_ID)).thenReturn(0L);
        when(sysMenuMapper.deleteById(MENU_ID)).thenReturn(1);

        sysMenuService.delete(MENU_ID, IDEMPOTENT_KEY);

        verify(sysMenuMapper).deleteById(MENU_ID);
    }

    @Test
    @DisplayName("显示隐藏：非法取值拒绝")
    void changeVisibleShouldValidateValue() {
        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.changeVisible(MENU_ID, 2, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(sysMenuMapper, never()).updateById(any(SysMenu.class));
    }

    @Test
    @DisplayName("显示隐藏：更新 visible 标记")
    void changeVisibleShouldUpdateFlag() {
        when(sysMenuMapper.selectById(MENU_ID)).thenReturn(menu(MENU_ID, PARENT_ID, "机构列表"));
        when(sysMenuMapper.updateById(any(SysMenu.class))).thenReturn(1);

        sysMenuService.changeVisible(MENU_ID, 0, IDEMPOTENT_KEY);

        ArgumentCaptor<SysMenu> captor = ArgumentCaptor.forClass(SysMenu.class);
        verify(sysMenuMapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getVisible().intValue());
    }

    @Test
    @DisplayName("排序：菜单不存在时报错")
    void sortShouldRejectUnknownMenu() {
        SysMenuSortDTO item = new SysMenuSortDTO();
        item.setId(MENU_ID);
        item.setSortNo(5);
        when(sysMenuMapper.updateById(any(SysMenu.class))).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> sysMenuService.sort(List.of(item), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MENU_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("按模块查看菜单树：父子组装且含建设中菜单")
    void treeShouldAssembleHierarchy() {
        SysMenu parent = menu(PARENT_ID, null, "机构管理");
        SysMenu child = menu(MENU_ID, PARENT_ID, "机构列表");
        child.setBuildStatus("BUILDING");
        when(sysMenuMapper.selectByModuleCode(MODULE_CONFIG)).thenReturn(List.of(parent, child));

        SysMenuQueryDTO query = new SysMenuQueryDTO();
        query.setModuleCode(MODULE_CONFIG);
        List<SysMenuVO> tree = sysMenuService.tree(query);

        assertEquals(1, tree.size());
        assertEquals(PARENT_ID, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("BUILDING", tree.get(0).getChildren().get(0).getBuildStatus());
    }

    @Test
    @DisplayName("按模块查看菜单树：按名称过滤后父节点缺失时子节点作为根")
    void treeShouldFilterByName() {
        SysMenu parent = menu(PARENT_ID, null, "机构管理");
        SysMenu child = menu(MENU_ID, PARENT_ID, "机构列表");
        when(sysMenuMapper.selectByModuleCode(MODULE_CONFIG)).thenReturn(List.of(parent, child));

        SysMenuQueryDTO query = new SysMenuQueryDTO();
        query.setModuleCode(MODULE_CONFIG);
        query.setMenuName("机构列表");
        List<SysMenuVO> tree = sysMenuService.tree(query);

        assertEquals(1, tree.size());
        assertTrue(tree.get(0).getChildren().isEmpty());
        assertEquals(MENU_ID, tree.get(0).getId());
    }

    private SysMenu menu(Long menuId, Long parentId, String menuName) {
        SysMenu menu = new SysMenu();
        menu.setId(menuId);
        menu.setParentId(parentId);
        menu.setModuleCode(MODULE_CONFIG);
        menu.setMenuCode("MENU_" + menuId);
        menu.setMenuName(menuName);
        menu.setMenuType("PAGE");
        menu.setVisible(1);
        menu.setBuildStatus("ENABLED");
        menu.setSortNo(10);
        menu.setStatus(OrgStatus.ENABLED.name());
        menu.setVersion(0);
        menu.setDelFlag(0);
        return menu;
    }

    private SysMenuAddDTO menuAddDTO(String menuCode, Long parentId, String moduleCode) {
        SysMenuAddDTO dto = new SysMenuAddDTO();
        dto.setMenuName("菜单" + menuCode);
        dto.setMenuCode(menuCode);
        dto.setModuleCode(moduleCode);
        dto.setParentId(parentId);
        dto.setMenuType("PAGE");
        return dto;
    }

    private SysMenuUpdateDTO menuUpdateDTO(String moduleCode) {
        SysMenuUpdateDTO dto = new SysMenuUpdateDTO();
        dto.setMenuName("机构列表");
        dto.setMenuCode("ORG_LIST");
        dto.setModuleCode(moduleCode);
        dto.setMenuType("PAGE");
        dto.setVersion(0);
        return dto;
    }
}
