package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgQueryDTO;
import com.target.ydbank.config.org.dto.SysOrgReferenceVO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.dto.SysOrgVO;
import com.target.ydbank.config.org.service.SysOrgService;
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

import java.util.List;

/**
 * 机构管理接口。
 * <p>
 * 依据《配置中心 · 组织结构》8.1：新增、修改、停用与启用、删除、查询（内部树形、外部列表）、查看引用关系；
 * 权限仅授予超级管理员与系统管理员，由 {@link Permission} 权限码经网关校验。
 */
@RestController
@RequestMapping("/config/org")
@Validated
public class SysOrgController {

    /** 所属页面菜单编码：机构管理 */
    private static final String PAGE_CODE = "CONFIG_ORG_ORG";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysOrgService sysOrgService;

    public SysOrgController(SysOrgService sysOrgService) {
        this.sysOrgService = sysOrgService;
    }

    /**
     * 新增机构。
     */
    @Permission(code = "CONFIG_ORG_CREATE", name = "机构新增", type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysOrgAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysOrgService.add(dto, idempotentKey));
    }

    /**
     * 修改机构，机构代码不可修改。
     */
    @Permission(code = "CONFIG_ORG_UPDATE", name = "机构修改", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{orgId}")
    public Result<Void> update(@PathVariable("orgId") Long orgId,
                               @Valid @RequestBody SysOrgUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysOrgService.update(orgId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除机构，被引用时仅可停用。
     */
    @Permission(code = "CONFIG_ORG_DELETE", name = "机构删除", type = PermissionType.DELETE, page = PAGE_CODE)
    @DeleteMapping("/{orgId}")
    public Result<Void> delete(@PathVariable("orgId") Long orgId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysOrgService.delete(orgId, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用机构。
     */
    @Permission(code = "CONFIG_ORG_ENABLE", name = "机构启用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{orgId}/enable")
    public Result<Void> enable(@PathVariable("orgId") Long orgId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysOrgService.enable(orgId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用机构，其下部门与岗位须先停用。
     */
    @Permission(code = "CONFIG_ORG_DISABLE", name = "机构停用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{orgId}/disable")
    public Result<Void> disable(@PathVariable("orgId") Long orgId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysOrgService.disable(orgId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询机构详情。
     */
    @Permission(code = "CONFIG_ORG_QUERY", name = "机构详情查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{orgId}")
    public Result<SysOrgVO> get(@PathVariable("orgId") Long orgId) {
        return Result.ok(sysOrgService.get(orgId));
    }

    /**
     * 查询内部机构树，传 rootId 时递归查询该机构子树。
     */
    @Permission(code = "CONFIG_ORG_TREE", name = "机构树查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/tree")
    public Result<List<SysOrgVO>> tree(@Valid SysOrgQueryDTO query) {
        return Result.ok(sysOrgService.tree(query));
    }

    /**
     * 查询外部机构列表（平铺分页）。
     */
    @Permission(code = "CONFIG_ORG_EXTERNAL_LIST", name = "外部机构列表查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/external")
    public Result<Page<SysOrgVO>> pageExternal(@Valid SysOrgQueryDTO query) {
        return Result.ok(sysOrgService.pageExternal(query));
    }

    /**
     * 查看机构引用关系：部门、用户与产品。
     */
    @Permission(code = "CONFIG_ORG_REFERENCE", name = "机构引用关系查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/{orgId}/references")
    public Result<SysOrgReferenceVO> references(@PathVariable("orgId") Long orgId) {
        return Result.ok(sysOrgService.references(orgId));
    }
}
