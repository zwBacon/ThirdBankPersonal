package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.service.v2.ParamVersionCommandService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * T14：参数版本内部入口（契约 §2.14）。
 *
 * <p>publish 仅内网 token 可调（网关同样封禁 {@code /v2/internal/**}）。</p>
 */
@RestController
@RequestMapping("/v2/param-versions")
@RequiredArgsConstructor
public class ParamVersionV2Controller {

    private final ParamVersionCommandService commandService;

    @PostMapping("/{versionId}/complete")
    public Result<Map<String, Object>> complete(@PathVariable String versionId) {
        return Result.ok(commandService.complete(versionId));
    }

    @PostMapping("/{versionId}/lock")
    public Result<Map<String, Object>> lock(@PathVariable String versionId) {
        return Result.ok(commandService.lock(versionId));
    }

    @PostMapping("/{versionId}/publish")
    public Result<Map<String, Object>> publish(@PathVariable String versionId,
                                               @RequestHeader(value = "X-Internal-Token", required = false) String token) {
        if (token == null || token.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.FORBIDDEN_V2);
        }
        return Result.ok(commandService.publish(versionId));
    }
}
