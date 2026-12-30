package com.target.ydbank.config.platform.controller;

import com.target.ydbank.config.platform.dto.DictItemAddDTO;
import com.target.ydbank.config.platform.dto.DictItemUpdateDTO;
import com.target.ydbank.config.platform.dto.DictItemVO;
import com.target.ydbank.config.platform.dto.DictTypeAddDTO;
import com.target.ydbank.config.platform.dto.DictTypeQueryDTO;
import com.target.ydbank.config.platform.dto.DictTypeUpdateDTO;
import com.target.ydbank.config.platform.dto.DictTypeVO;
import com.target.ydbank.config.platform.service.PlatformDictService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
 * 字典管理接口。
 * <p>
 * 依据《平台能力》9.3、R-020、R-021：模块字典仅本模块可见可改，全局字典由平台维护、业务模块只读；
 * 字典项不可删除，仅可停用。
 */
@RestController
@RequestMapping("/config/platform/dict")
@Validated
public class PlatformDictController {

    /** 所属页面菜单编码：字典管理 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_DICT";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final PlatformDictService platformDictService;

    public PlatformDictController(PlatformDictService platformDictService) {
        this.platformDictService = platformDictService;
    }

    /**
     * 查询字典类型：本模块字典 + 全局字典（只读标记）。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_TYPE_QUERY", name = "字典类型查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/types")
    public Result<List<DictTypeVO>> listTypes(@Valid DictTypeQueryDTO query) {
        return Result.ok(platformDictService.listTypes(query));
    }

    /**
     * 新增模块字典类型。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_TYPE_CREATE", name = "字典类型新增", type = PermissionType.CREATE,
            page = PAGE_CODE)
    @PostMapping("/types")
    public Result<Long> addType(@Valid @RequestBody DictTypeAddDTO dto,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        return Result.ok(platformDictService.addType(dto, idempotentKey));
    }

    /**
     * 修改字典类型名称与描述。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_TYPE_UPDATE", name = "字典类型修改", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/types/{typeId}")
    public Result<Void> updateType(@PathVariable("typeId") Long typeId,
                                   @Valid @RequestBody DictTypeUpdateDTO dto,
                                   @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                   String idempotentKey) {
        platformDictService.updateType(typeId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 按字典类型编码查询字典项。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_ITEM_QUERY", name = "字典项查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping("/items")
    public Result<List<DictItemVO>> listItems(@RequestParam("dictTypeCode") String dictTypeCode,
                                              @RequestParam(value = "moduleCode", required = false)
                                              String moduleCode) {
        return Result.ok(platformDictService.listItems(dictTypeCode, moduleCode));
    }

    /**
     * 新增字典项：字典值创建后不可修改。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_ITEM_CREATE", name = "字典项新增", type = PermissionType.CREATE,
            page = PAGE_CODE)
    @PostMapping("/items")
    public Result<Long> addItem(@Valid @RequestBody DictItemAddDTO dto,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        return Result.ok(platformDictService.addItem(dto, idempotentKey));
    }

    /**
     * 修改字典项显示名、排序与备注。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_ITEM_UPDATE", name = "字典项修改", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/items/{itemId}")
    public Result<Void> updateItem(@PathVariable("itemId") Long itemId,
                                   @Valid @RequestBody DictItemUpdateDTO dto,
                                   @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                   String idempotentKey) {
        platformDictService.updateItem(itemId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用或停用字典项。
     */
    @Permission(code = "CONFIG_PLATFORM_DICT_ITEM_ENABLED", name = "字典项启停", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PostMapping("/items/{itemId}/enabled")
    public Result<Void> changeItemEnabled(@PathVariable("itemId") Long itemId,
                                          @RequestParam("enabledFlag") @Min(0) @Max(1) Integer enabledFlag,
                                          @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                          String idempotentKey) {
        platformDictService.changeItemEnabled(itemId, enabledFlag, idempotentKey);
        return Result.ok();
    }
}
