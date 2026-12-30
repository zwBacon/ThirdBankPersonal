package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.feign.ConfigApprovalFeignClient;
import org.springframework.stereotype.Component;

/**
 * 申报审批网关实现：调用配置中心审批契约，契约失败统一按系统内部错误处理。
 */
@Component
public class ConfigProductApprovalGateway implements ProductApprovalGateway {

    private final ConfigApprovalFeignClient configApprovalFeignClient;

    public ConfigProductApprovalGateway(ConfigApprovalFeignClient configApprovalFeignClient) {
        this.configApprovalFeignClient = configApprovalFeignClient;
    }

    @Override
    public ApprovalInstanceDTO submit(ApprovalSubmitCommand command, String idempotentKey) {
        return unwrap(configApprovalFeignClient.submit(command, idempotentKey));
    }

    @Override
    public ApprovalInstanceDTO getInstance(Long productId, String bizType) {
        return unwrap(configApprovalFeignClient.getInstanceByBiz(ProductConstants.MODULE_CODE,
                bizType, String.valueOf(productId)));
    }

    @Override
    public boolean hasEnabledFlow() {
        return hasEnabledFlow(ProductConstants.BIZ_TYPE_DECLARE);
    }

    @Override
    public boolean hasEnabledFlow(String bizType) {
        Boolean enabled = unwrap(configApprovalFeignClient.hasEnabledFlow(ProductConstants.MODULE_CODE, bizType));
        return Boolean.TRUE.equals(enabled);
    }

    @Override
    public void manualSubmit(Long instanceId, String idempotentKey) {
        unwrap(configApprovalFeignClient.manualSubmit(instanceId, idempotentKey));
    }

    private <T> T unwrap(Result<T> result) {
        if (result == null) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "配置中心审批契约无响应");
        }
        if (result.getCode() != Result.SUCCESS_CODE) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, result.getMsg());
        }
        return result.getData();
    }
}
