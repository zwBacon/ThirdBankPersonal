package com.target.ydbank.config.org.support;

import com.target.ydbank.config.org.entity.SysPermission;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权限扫描注册单元测试：启动扫描注册未登记的权限码，已登记的权限码不覆盖（R-012）。
 */
@ExtendWith(MockitoExtension.class)
class PermissionScannerTest {

    @Mock
    private ApplicationContext applicationContext;

    @Mock
    private SysPermissionMapper sysPermissionMapper;

    @Mock
    private SysMenuMapper sysMenuMapper;

    private RequestMappingHandlerMapping handlerMapping;

    private PermissionScanner scanner;

    @BeforeEach
    void setUp() {
        handlerMapping = mock(RequestMappingHandlerMapping.class);
        lenient().when(applicationContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class))
                .thenReturn(handlerMapping);
        scanner = new PermissionScanner(applicationContext, sysPermissionMapper, sysMenuMapper, true);
    }

    @Test
    @DisplayName("扫描注册：未登记权限码写入 sys_permission，模块与所属页面由注解解析")
    void scanShouldRegisterNewPermissions() {
        SampleController controller = new SampleController();
        Map<RequestMappingInfo, HandlerMethod> methods = new LinkedHashMap<>();
        methods.put(info(), handlerMethod(controller, "createMenu"));
        methods.put(info(), handlerMethod(controller, "listPermission"));
        when(handlerMapping.getHandlerMethods()).thenReturn(methods);
        when(sysPermissionMapper.selectByPermCode(anyString())).thenReturn(null);
        when(sysMenuMapper.selectIdByMenuCode("CONFIG_MENU")).thenReturn(3004L);
        when(sysMenuMapper.selectIdByMenuCode("CONFIG_PERM")).thenReturn(null);

        int registered = scanner.scan();

        assertEquals(2, registered);
        ArgumentCaptor<SysPermission> captor = ArgumentCaptor.forClass(SysPermission.class);
        verify(sysPermissionMapper, times(2)).insert(captor.capture());
        SysPermission menuPermission = captor.getAllValues().get(0);
        assertEquals("CONFIG_MENU_CREATE", menuPermission.getPermCode());
        assertEquals("菜单新增", menuPermission.getPermName());
        assertEquals("CREATE", menuPermission.getPermType());
        assertEquals("CONFIG", menuPermission.getModuleCode());
        assertEquals(3004L, menuPermission.getMenuId());
        assertNull(menuPermission.getGroupName(), "扫描新增权限为未分组待归类");
        assertEquals("ENABLED", menuPermission.getStatus());

        SysPermission permPermission = captor.getAllValues().get(1);
        assertEquals("CONFIG_PERM_LIST", permPermission.getPermCode());
        assertEquals("QUERY", permPermission.getPermType());
        assertNull(permPermission.getMenuId(), "所属页面未注册时保持未归类");
    }

    @Test
    @DisplayName("扫描注册：已登记的权限码不覆盖名称与分组（R-012）")
    void scanShouldKeepExistingPermission() {
        SampleController controller = new SampleController();
        when(handlerMapping.getHandlerMethods())
                .thenReturn(Map.of(info(), handlerMethod(controller, "createMenu")));
        SysPermission existing = new SysPermission();
        existing.setPermCode("CONFIG_MENU_CREATE");
        when(sysPermissionMapper.selectByPermCode("CONFIG_MENU_CREATE")).thenReturn(existing);

        int registered = scanner.scan();

        assertEquals(0, registered);
        verify(sysPermissionMapper, never()).insert(any(SysPermission.class));
    }

    @Test
    @DisplayName("扫描注册：权限码重复定义只注册一次")
    void scanShouldRegisterDuplicatedCodeOnce() {
        SampleController controller = new SampleController();
        Map<RequestMappingInfo, HandlerMethod> methods = new LinkedHashMap<>();
        methods.put(info(), handlerMethod(controller, "createMenu"));
        methods.put(info(), handlerMethod(controller, "createMenuAgain"));
        when(handlerMapping.getHandlerMethods()).thenReturn(methods);
        when(sysPermissionMapper.selectByPermCode(anyString())).thenReturn(null);
        when(sysMenuMapper.selectIdByMenuCode("CONFIG_MENU")).thenReturn(3004L);

        int registered = scanner.scan();

        assertEquals(1, registered);
        verify(sysPermissionMapper, times(1)).insert(any(SysPermission.class));
    }

    @Test
    @DisplayName("扫描开关关闭时不访问处理器映射")
    void scanShouldBeSkippedWhenDisabled() {
        PermissionScanner disabledScanner = new PermissionScanner(applicationContext, sysPermissionMapper,
                sysMenuMapper, false);

        disabledScanner.run(null);

        verify(applicationContext, never()).getBean(anyString(), any(Class.class));
    }

    private RequestMappingInfo info() {
        return mock(RequestMappingInfo.class);
    }

    private HandlerMethod handlerMethod(Object bean, String methodName) {
        try {
            return new HandlerMethod(bean, SampleController.class.getMethod(methodName));
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 扫描目标样例控制器。
     */
    static class SampleController {

        @Permission(code = "CONFIG_MENU_CREATE", name = "菜单新增", type = PermissionType.CREATE, page = "CONFIG_MENU")
        public void createMenu() {
        }

        @Permission(code = "CONFIG_MENU_CREATE", name = "菜单新增重复定义", type = PermissionType.CREATE,
                page = "CONFIG_MENU")
        public void createMenuAgain() {
        }

        @Permission(code = "CONFIG_PERM_LIST", name = "权限列表", type = PermissionType.QUERY, page = "CONFIG_PERM")
        public void listPermission() {
        }

        public void withoutAnnotation() {
        }
    }
}
