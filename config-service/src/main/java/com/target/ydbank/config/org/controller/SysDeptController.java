package com.target.ydbank.config.org.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptQueryDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.dto.SysDeptVO;
import com.target.ydbank.config.org.service.SysDeptService;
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
 * 部门管理接口。
 * <p>
 * 依据《配置中心 · 组织结构》8.2：新增、修改、停用与启用、删除、按机构筛选查询；
 * 权限仅授予超级管理员与系统管理员，由 {@link Permission} 权限码经网关校验。
 */
@RestController
@RequestMapping("/config/org/dept")
@Validated
public class SysDeptController {

    /** 所属页面菜单编码：部门管理 */
    private static final String PAGE_CODE = "CONFIG_ORG_DEPT";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final SysDeptService sysDeptService;

    public SysDeptController(SysDeptService sysDeptService) {
        this.sysDeptService = sysDeptService;
    }

    /**
     * 新增部门。
     */
    @Permission(code = "CONFIG_ORG_DEPT_CREATE", name = "部门新增", type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody SysDeptAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(sysDeptService.add(dto, idempotentKey));
    }

    /**
     * 修改部门。
     */
    @Permission(code = "CONFIG_ORG_DEPT_UPDATE", name = "部门修改", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{deptId}")
    public Result<Void> update(@PathVariable("deptId") Long deptId,
                               @Valid @RequestBody SysDeptUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysDeptService.update(deptId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除部门，被岗位或用户引用时仅可停用。
     */
    @Permission(code = "CONFIG_ORG_DEPT_DELETE", name = "部门删除", type = PermissionType.DELETE, page = PAGE_CODE)
    @DeleteMapping("/{deptId}")
    public Result<Void> delete(@PathVariable("deptId") Long deptId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysDeptService.delete(deptId, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用部门。
     */
    @Permission(code = "CONFIG_ORG_DEPT_ENABLE", name = "部门启用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{deptId}/enable")
    public Result<Void> enable(@PathVariable("deptId") Long deptId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysDeptService.enable(deptId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用部门。
     */
    @Permission(code = "CONFIG_ORG_DEPT_DISABLE", name = "部门停用", type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{deptId}/disable")
    public Result<Void> disable(@PathVariable("deptId") Long deptId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        sysDeptService.disable(deptId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询部门详情。
     */
    @Permission(code = "CONFIG_ORG_DEPT_QUERY", name = "部门详情查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{deptId}")
    public Result<SysDeptVO> get(@PathVariable("deptId") Long deptId) {
        return Result.ok(sysDeptService.get(deptId));
    }

    /**
     * 按机构筛选查询部门列表。
     */
    @Permission(code = "CONFIG_ORG_DEPT_LIST", name = "部门列表查询", type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping
    public Result<Page<SysDeptVO>> page(@Valid SysDeptQueryDTO query) {
        return Result.ok(sysDeptService.page(query));
    }
}
