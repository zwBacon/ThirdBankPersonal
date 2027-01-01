package com.target.ydbank.config.org.support;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.target.ydbank.config.org.entity.SysPermission;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.contract.dto.PermissionDefinitionDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 权限资源扫描注册：服务启动时扫描所有标注 {@code @Permission} 的 Controller 方法，
 * 未注册的权限码写入 sys_permission。
 * <p>
 * 依据《菜单与权限》9.2、R-012：权限码由代码定义、不可修改，权限资源不可手工新增；
 * 已注册的权限码不覆盖名称与分组（分组由管理员在权限管理中归类）；
 * 新增权限默认未分组待归类，所属页面按注解 page 解析，解析不到菜单时保持未归类。
 */
@Component
public class PermissionScanner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PermissionScanner.class);

    /** 默认扫描的处理器映射器 Bean 名称 */
    private static final String HANDLER_MAPPING_BEAN = "requestMappingHandlerMapping";

    private final ApplicationContext applicationContext;

    private final SysPermissionMapper sysPermissionMapper;

    private final SysMenuMapper sysMenuMapper;

    private final boolean scanEnabled;

    public PermissionScanner(ApplicationContext applicationContext, SysPermissionMapper sysPermissionMapper,
                             SysMenuMapper sysMenuMapper,
                             @Value("${ydbank.permission.scan-enabled:true}") boolean scanEnabled) {
        this.applicationContext = applicationContext;
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.scanEnabled = scanEnabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!scanEnabled) {
            log.info("权限资源扫描已关闭（ydbank.permission.scan-enabled=false）");
            return;
        }
        try {
            int registered = scan();
            log.info("权限资源扫描完成，新注册 {} 项", registered);
        } catch (RuntimeException ex) {
            // 扫描失败不阻断服务启动，权限资源可在下次启动补齐
            log.error("权限资源扫描注册失败", ex);
        }
    }

    /**
     * 执行一次扫描，返回新注册的权限资源数量。
     */
    public int scan() {
        RequestMappingHandlerMapping handlerMapping = applicationContext.getBean(HANDLER_MAPPING_BEAN,
                RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> handlerMethods = handlerMapping.getHandlerMethods();
        Set<String> scannedCodes = new HashSet<>();
        int registered = 0;
        for (HandlerMethod handlerMethod : handlerMethods.values()) {
            Permission permission = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getMethod(),
                    Permission.class);
            if (permission == null || !StringUtils.hasText(permission.code())) {
                continue;
            }
            String permCode = permission.code().trim();
            if (!scannedCodes.add(permCode)) {
                log.warn("权限码重复定义：{}，位置 {}", permCode, handlerMethod.getShortLogMessage());
                continue;
            }
            if (registerDefinition(permCode, permission.name(), permission.type().name(), permission.page())) {
                registered++;
            }
        }
        return registered;
    }

    /**
     * 登记其他业务服务提交的权限定义：权限码已登记则跳过，不覆盖名称与分组（R-012）。
     *
     * @return 本次新登记的权限资源数量
     */
    public int registerDefinitions(List<PermissionDefinitionDTO> definitions) {
        if (definitions == null || definitions.isEmpty()) {
            return 0;
        }
        Set<String> handledCodes = new HashSet<>();
        int registered = 0;
        for (PermissionDefinitionDTO definition : definitions) {
            if (definition == null || !StringUtils.hasText(definition.getPermCode())) {
                continue;
            }
            String permCode = definition.getPermCode().trim();
            if (!handledCodes.add(permCode)) {
                continue;
            }
            if (registerDefinition(permCode, definition.getPermName(), definition.getPermType(),
                    definition.getPageCode())) {
                registered++;
            }
        }
        return registered;
    }

    /**
     * 注册单个权限资源：已登记不覆盖，模块与所属页面由页面编码解析，分组留空待归类。
     */
    private boolean registerDefinition(String permCode, String permName, String permType, String pageCode) {
        if (sysPermissionMapper.selectByPermCode(permCode) != null) {
            return false;
        }
        SysPermission entity = new SysPermission();
        entity.setId(IdWorker.getId());
        entity.setPermCode(permCode);
        entity.setPermName(StringUtils.hasText(permName) ? permName : permCode);
        entity.setPermType(StringUtils.hasText(permType) ? permType : PermissionType.OTHER.name());
        entity.setModuleCode(resolveModuleCode(pageCode, permCode));
        entity.setMenuId(resolveMenuId(pageCode));
        entity.setStatus(OrgStatus.ENABLED.name());
        try {
            sysPermissionMapper.insert(entity);
            return true;
        } catch (DuplicateKeyException ex) {
            // 多实例并发扫描时由唯一索引兜底
            log.info("权限码已被其他实例注册：{}", permCode);
            return false;
        }
    }

    /**
     * 解析所属模块：优先取所属页面编码的首段，无页面时取权限码首段。
     */
    private String resolveModuleCode(String pageCode, String permCode) {
        String source = StringUtils.hasText(pageCode) ? pageCode : permCode;
        int index = source.indexOf('_');
        return index > 0 ? source.substring(0, index) : source;
    }

    /**
     * 解析所属页面菜单：页面未注册时返回空，权限资源保持未归类。
     */
    private Long resolveMenuId(String pageCode) {
        return StringUtils.hasText(pageCode) ? sysMenuMapper.selectIdByMenuCode(pageCode) : null;
    }
}
