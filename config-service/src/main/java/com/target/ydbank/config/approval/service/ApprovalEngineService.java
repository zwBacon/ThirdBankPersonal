package com.target.ydbank.config.approval.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.approval.dto.ApproveDTO;
import com.target.ydbank.config.approval.dto.HistoryVO;
import com.target.ydbank.config.approval.dto.InstanceDetailVO;
import com.target.ydbank.config.approval.dto.InstanceQueryDTO;
import com.target.ydbank.config.approval.dto.InstanceVO;
import com.target.ydbank.config.approval.dto.RejectDTO;
import com.target.ydbank.config.approval.dto.ReturnDTO;
import com.target.ydbank.config.approval.dto.SubmitDTO;
import com.target.ydbank.config.approval.dto.TaskQueryDTO;
import com.target.ydbank.config.approval.dto.TaskVO;
import com.target.ydbank.config.approval.dto.TransferDTO;

import java.util.List;

/**
 * 审批引擎服务：提交、审批、拒绝、退回、转办、终止、角标、任务与历史查询。
 * <p>
 * 依据《平台能力》10.2、10.3 与 R-016（提交快照节点）、R-017（无模板置待审批）、
 * R-018（按模块工作日计算时限）、R-019（连续两次超时重提升级）、R-034（状态条件更新）。
 */
public interface ApprovalEngineService {

    /**
     * 业务提交：按启用模板创建实例与首个节点任务并快照节点配置。
     *
     * @return 审批实例编号
     */
    String submit(SubmitDTO dto, String idempotentKey);

    /**
     * 台账手动提交：无可用模板时落地的待提交实例重新发起。
     */
    void manualSubmit(Long instanceId, String idempotentKey);

    /**
     * 审批通过：通过后推进到下一节点，终审通过则实例通过。
     */
    void approve(Long taskId, ApproveDTO dto, String idempotentKey);

    /**
     * 审批拒绝：实例置已拒绝。
     */
    void reject(Long taskId, RejectDTO dto, String idempotentKey);

    /**
     * 审批退回：按节点退回策略退回上一节点或提交人，或终止流程。
     */
    void returnBack(Long taskId, ReturnDTO dto, String idempotentKey);

    /**
     * 加签转办：任务转由目标用户处理并留痕。
     */
    void transfer(Long taskId, TransferDTO dto, String idempotentKey);

    /**
     * 终止实例：在途任务统一退回。
     */
    void terminate(Long instanceId, String idempotentKey);

    /**
     * 任务提醒：写提醒留痕，任务保持待审批。
     */
    void remind(Long taskId, String idempotentKey);

    /**
     * 菜单角标：当前用户待审批任务数（含委托范围内任务）。
     */
    long pendingCount();

    /**
     * 待我审批任务分页。
     */
    Page<TaskVO> pageTasks(TaskQueryDTO query);

    /**
     * 我提交的实例分页。
     */
    Page<InstanceVO> pageSubmitted(InstanceQueryDTO query);

    /**
     * 抄送我的实例清单。
     */
    List<InstanceVO> listCarbonCopy(String moduleCode);

    /**
     * 实例详情：含任务清单与审批历史。
     */
    InstanceDetailVO getInstance(Long instanceId);

    /**
     * 审批历史：按业务或实例查询。
     */
    List<HistoryVO> listHistory(Long instanceId);

    /**
     * 按业务对象查询最近一条实例，供服务间契约与业务台账回显使用。
     */
    InstanceVO getInstanceByBiz(String moduleCode, String bizType, String bizId);

    /**
     * 检查指定模块与业务类型是否存在启用中的审批模板，供业务台账判定手动提交可用性。
     */
    boolean hasEnabledFlow(String moduleCode, String bizType);

    /**
     * 统计指定用户在某模块下的待审批任务数，供用户停用前在途交接校验使用。
     */
    long countPendingTasks(Long userId, String moduleCode);
}
