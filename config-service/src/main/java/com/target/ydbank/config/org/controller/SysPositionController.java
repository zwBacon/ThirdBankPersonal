package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionQueryDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPositionVO;
import com.target.ydbank.config.org.service.SysPositionService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 岗位管理接口。
 * <p>
 * 依据《配置中心 · 组织结构》8.3：新增、修改、停用与启用、删除、按机构与部门组合筛选；
 * 权限仅授予超级管理员与系统管理员，由 {@link Permission} 权限码经网关校验。
 */
@RestController
@RequestMapping("/config/org/position")
@Validated
public class SysPositionController {

    /** 所属页面菜单编码：岗位管理 */
    private static final String PAGE_CODE = "CONFIG_ORG_POSITION";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysPositionService sysPositionService;

    public SysPositionController(SysPositionService sysPositionService) {
        this.sysPositionService = sysPositionService;
    }

    /**
     * 新增岗位。
     */
    @Permission(code = "CONFIG_ORG_POSITION_CREATE", name = "岗位新增", type = PermissionType.CREATE,
            page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysPositionAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysPositionService.add(dto, idempotentKey));
    }

    /**
     * 修改岗位。
     */
    @Permission(code = "CONFIG_ORG_POSITION_UPDATE", name = "岗位修改", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/{positionId}")
    public Result<Void> update(@PathVariable("positionId") Long positionId,
                               @Valid @RequestBody SysPositionUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPositionService.update(positionId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除岗位，被用户引用时仅可停用。
     */
    @Permission(code = "CONFIG_ORG_POSITION_DELETE", name = "岗位删除", type = PermissionType.DELETE,
            page = PAGE_CODE)
    @DeleteMapping("/{positionId}")
    public Result<Void> delete(@PathVariable("positionId") Long positionId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPositionService.delete(positionId, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用岗位。
     */
    @Permission(code = "CONFIG_ORG_POSITION_ENABLE", name = "岗位启用", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/{positionId}/enable")
    public Result<Void> enable(@PathVariable("positionId") Long positionId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPositionService.enable(positionId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用岗位。
     */
    @Permission(code = "CONFIG_ORG_POSITION_DISABLE", name = "岗位停用", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/{positionId}/disable")
    public Result<Void> disable(@PathVariable("positionId") Long positionId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysPositionService.disable(positionId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询岗位详情。
     */
    @Permission(code = "CONFIG_ORG_POSITION_QUERY", name = "岗位详情查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{positionId}")
    public Result<SysPositionVO> get(@PathVariable("positionId") Long positionId) {
        return Result.ok(sysPositionService.get(positionId));
    }

    /**
     * 按机构与部门组合筛选查询岗位列表。
     */
    @Permission(code = "CONFIG_ORG_POSITION_LIST", name = "岗位列表查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping
    public Result<Page<SysPositionVO>> page(@Valid SysPositionQueryDTO query) {
        return Result.ok(sysPositionService.page(query));
    }
}
