package com.target.ydbank.config.platform.controller;

import com.target.ydbank.config.platform.dto.ParamUpdateDTO;
import com.target.ydbank.config.platform.dto.ParamVO;
import com.target.ydbank.config.platform.service.PlatformParamService;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 参数管理接口。
 * <p>
 * 依据《平台能力》9.4：参数键不可改、值可改，变更留审计。
 */
@RestController
@RequestMapping("/config/platform/param")
@Validated
public class PlatformParamController {

    /** 所属页面菜单编码：参数管理 */
    private static final String PAGE_CODE = "CONFIG_PLATFORM_PARAM";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final PlatformParamService platformParamService;

    public PlatformParamController(PlatformParamService platformParamService) {
        this.platformParamService = platformParamService;
    }

    /**
     * 查询参数清单。
     */
    @Permission(code = "CONFIG_PLATFORM_PARAM_QUERY", name = "参数清单查询", type = PermissionType.QUERY,
            page = PAGE_CODE)
    @GetMapping
    public Result<List<ParamVO>> list(@RequestParam(value = "moduleCode", required = false) String moduleCode) {
        return Result.ok(platformParamService.list(moduleCode));
    }

    /**
     * 修改参数值：参数键不可改。
     */
    @Permission(code = "CONFIG_PLATFORM_PARAM_UPDATE", name = "参数值修改", type = PermissionType.UPDATE,
            page = PAGE_CODE)
    @PutMapping("/{paramId}")
    public Result<ParamVO> updateValue(@PathVariable("paramId") Long paramId,
                                       @Valid @RequestBody ParamUpdateDTO dto,
                                       @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                       String idempotentKey) {
        return Result.ok(platformParamService.updateValue(paramId, dto, idempotentKey));
    }
}
