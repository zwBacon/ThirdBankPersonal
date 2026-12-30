package com.target.ydbank.config.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 配置中心提供给业务模块的审批契约（服务间内部接口）。
 * <p>
 * 依据《平台能力》10.1~10.3、《服务架构》4.3「feign 对外契约」：
 * 业务模块提交审批只经本契约，禁止直连配置中心数据库；内部接口统一挂载 /config/internal 前缀。
 */
@RequestMapping("/config/internal/approval")
public interface ConfigApprovalFeignApi {

    /**
     * 提交审批：业务数据已保存后调用，无可用模板时实例置待审批（R-017）。
     *
     * @param command       提交命令，模块编码与提交人由调用方指定
     * @param idempotentKey 幂等键
     * @return 审批实例摘要
     */
    @PostMapping("/submit")
    Result<ApprovalInstanceDTO> submit(@RequestBody ApprovalSubmitCommand command,
                                       @RequestHeader(value = "Idempotent-Key", required = false)
                                       String idempotentKey);

    /**
     * 检查指定模块与业务类型是否存在启用中的审批模板。
     * <p>
     * 业务台账据此判定「提交审批」动作是否可执行（无可用模板时置待审批，模板可用后手动提交）。
     */
    @GetMapping("/flows/enabled")
    Result<Boolean> hasEnabledFlow(@RequestParam("moduleCode") String moduleCode,
                                   @RequestParam("bizType") String bizType);

    /**
     * 台账手动提交：无可用模板时落地的待提交实例，在模板可用后重新发起。
     */
    @PostMapping("/instances/{instanceId}/manual-submit")
    Result<Void> manualSubmit(@PathVariable("instanceId") Long instanceId,
                              @RequestHeader(value = "Idempotent-Key", required = false) String idempotentKey);

    /**
     * 按业务对象查询最近一条审批实例。
     */
    @GetMapping("/instances/by-biz")
    Result<ApprovalInstanceDTO> getInstanceByBiz(@RequestParam("moduleCode") String moduleCode,
                                                 @RequestParam("bizType") String bizType,
                                                 @RequestParam("bizId") String bizId);

    /**
     * 统计用户在指定模块下的待审批任务数，用于用户停用前的在途交接校验。
     */
    @GetMapping("/tasks/pending-count")
    Result<Long> countPendingTasks(@RequestParam("userId") Long userId,
                                   @RequestParam("moduleCode") String moduleCode);
}
