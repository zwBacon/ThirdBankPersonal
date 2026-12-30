package com.target.ydbank.product.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 配置中心审批契约客户端（路径对齐 {@code ConfigApprovalFeignApi}）。
 * <p>
 * 依据《服务架构》4.3：业务模块提交审批只经本契约，禁止直连配置中心数据库；
 * 提交、手动提交均携带幂等键，防止重复创建审批实例（R-035）。
 */
@FeignClient(name = "config-service", contextId = "productConfigApprovalFeignClient",
        path = "/config/internal/approval")
public interface ConfigApprovalFeignClient {

    /**
     * 提交审批：无可用模板时实例置待审批（R-017）。
     */
    @PostMapping("/submit")
    Result<ApprovalInstanceDTO> submit(@RequestBody ApprovalSubmitCommand command,
                                       @RequestHeader(value = "Idempotent-Key", required = false)
                                       String idempotentKey);

    /**
     * 检查模块与业务类型是否存在启用中的审批模板。
     */
    @GetMapping("/flows/enabled")
    Result<Boolean> hasEnabledFlow(@RequestParam("moduleCode") String moduleCode,
                                   @RequestParam("bizType") String bizType);

    /**
     * 台账手动提交：待提交实例在模板可用后重新发起。
     */
    @PostMapping("/instances/{instanceId}/manual-submit")
    Result<Void> manualSubmit(@PathVariable("instanceId") Long instanceId,
                              @RequestHeader(value = "Idempotent-Key", required = false)
                              String idempotentKey);

    /**
     * 按业务对象查询最近一条审批实例。
     */
    @GetMapping("/instances/by-biz")
    Result<ApprovalInstanceDTO> getInstanceByBiz(@RequestParam("moduleCode") String moduleCode,
                                                 @RequestParam("bizType") String bizType,
                                                 @RequestParam("bizId") String bizId);
}
