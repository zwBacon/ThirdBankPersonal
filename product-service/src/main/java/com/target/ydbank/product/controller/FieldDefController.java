package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefQueryDTO;
import com.target.ydbank.product.dto.FieldDefSnapshotVO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVO;
import com.target.ydbank.product.dto.FieldDefVersionVO;
import com.target.ydbank.product.service.FieldDefService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 产品字段定义管理接口。
 * <p>
 * 依据《产品中心》11.2、《附录 C》R-024：字段定义按产品类型与版本维护，
 * 任何变更生成新版本且历史版本只读；{@code /snapshot} 供产品创建时快照版本，
 * 快照完成后字段定义的后续变更不影响该产品。
 * <p>
 * [待确认] 说明书菜单树未定义「字段定义管理」页面，权限资源按未归类注册（page 为空）。
 */
@RestController
@RequestMapping("/product/field-def")
@Validated
public class FieldDefController {

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final FieldDefService fieldDefService;

    public FieldDefController(FieldDefService fieldDefService) {
        this.fieldDefService = fieldDefService;
    }

    /**
     * 新增字段定义，生成新的字段定义版本。
     */
    @Permission(code = "PRODUCT_FIELD_CREATE", name = "字段定义新增", type = PermissionType.CREATE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody FieldDefAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(fieldDefService.add(dto, idempotentKey));
    }

    /**
     * 修改字段定义，仅当前版本可改并生成新版本。
     */
    @Permission(code = "PRODUCT_FIELD_UPDATE", name = "字段定义修改", type = PermissionType.UPDATE)
    @PutMapping("/{fieldId}")
    public Result<Void> update(@PathVariable("fieldId") Long fieldId,
                               @Valid @RequestBody FieldDefUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        fieldDefService.update(fieldId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用字段定义，生成新版本。
     */
    @Permission(code = "PRODUCT_FIELD_ENABLE", name = "字段定义启用", type = PermissionType.UPDATE)
    @PostMapping("/{fieldId}/enable")
    public Result<Void> enable(@PathVariable("fieldId") Long fieldId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        fieldDefService.enable(fieldId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用字段定义，生成新版本。
     */
    @Permission(code = "PRODUCT_FIELD_DISABLE", name = "字段定义停用", type = PermissionType.UPDATE)
    @PostMapping("/{fieldId}/disable")
    public Result<Void> disable(@PathVariable("fieldId") Long fieldId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        fieldDefService.disable(fieldId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询字段定义清单，未指定版本时返回当前版本。
     */
    @Permission(code = "PRODUCT_FIELD_LIST", name = "字段定义列表查询", type = PermissionType.QUERY)
    @GetMapping("/list")
    public Result<List<FieldDefVO>> list(@Valid FieldDefQueryDTO query) {
        return Result.ok(fieldDefService.list(query));
    }

    /**
     * 查询字段定义版本清单。
     */
    @Permission(code = "PRODUCT_FIELD_VERSION_LIST", name = "字段定义版本查询", type = PermissionType.QUERY)
    @GetMapping("/versions")
    public Result<List<FieldDefVersionVO>> versions(@RequestParam("prodTypeId") Long prodTypeId) {
        return Result.ok(fieldDefService.versions(prodTypeId));
    }

    /**
     * 快照字段定义版本（R-024）：产品创建时调用，返回值须随产品保存。
     */
    @Permission(code = "PRODUCT_FIELD_SNAPSHOT", name = "字段定义版本快照", type = PermissionType.QUERY)
    @GetMapping("/snapshot")
    public Result<FieldDefSnapshotVO> snapshot(@RequestParam("prodTypeId") Long prodTypeId) {
        return Result.ok(fieldDefService.snapshot(prodTypeId));
    }
}
