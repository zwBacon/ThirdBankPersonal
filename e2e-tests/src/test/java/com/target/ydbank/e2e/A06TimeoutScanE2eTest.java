package com.target.ydbank.e2e;

import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import com.target.ydbank.e2e.support.E2eConfig;
import com.target.ydbank.e2e.support.SqlProbe;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

/**
 * 验收链路 6 的补充断言：超时扫描退回（《平台能力》10.2、R-018、附录 E 第 6 条）。
 * <p>
 * 超时扫描由每日 08:00 的调度任务触发（ApprovalTimeoutJob），对外无 HTTP 契约；
 * 因此本用例要求环境提供运维/调度触发入口 {@code E2E_TIMEOUT_TRIGGER_URL} 与配置中心库连接串，
 * 未提供时按断言跳过并在测试报告中记录原因，不以空结果冒充通过。
 */
@Tag("e2e-timeout")
class A06TimeoutScanE2eTest extends E2eSupport {

    /** 超时扫描后的任务终态（《平台能力》10.2：超时退回） */
    private static final Set<String> TIMEOUT_TERMINAL = Set.of("TIMEOUT_RETURNED", "RETURNED", "TERMINATED");

    @Test
    @DisplayName("链路6补充：超时扫描按节点超时策略退回任务")
    void timeoutScanReturnsOverdueTask() {
        Assumptions.assumeTrue(E2eConfig.TIMEOUT_TRIGGER_URL != null && !E2eConfig.TIMEOUT_TRIGGER_URL.isBlank(),
                "未配置 E2E_TIMEOUT_TRIGGER_URL（超时扫描触发入口；ApprovalTimeoutJob 仅提供 @Scheduled 08:00），"
                        + "跳过超时扫描断言");
        SqlProbe.requireConfigured(SqlProbe.Db.CONFIG);

        createEnabledFlow("A6T", "端到端-超时审批流", BIZ_DECLARE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);
        String prodCode = unique("PRD", "A6T");
        String prodName = "端到端-超时产品A6T";
        long productId = createDraft(prodCode, prodName);
        updateDraft(productId, prodCode, prodName, -1);
        long instanceId = submitDeclare(productId).path("instanceId").asLong();
        E2eAssertions.assertRule(instanceId > 0, "《平台能力》10.1", "超时用例提交申报",
                "未创建审批实例，无法验证超时扫描");

        Object taskIdValue = SqlProbe.single(SqlProbe.Db.CONFIG,
                "select id from plt_approval_task where instance_id = ? and status = 'PENDING' "
                        + "order by node_seq asc limit 1", instanceId);
        E2eAssertions.assertRule(taskIdValue instanceof Number, "《平台能力》10.2", "查询待审批任务",
                "实例 " + instanceId + " 在配置中心库中不存在待审批任务");
        long taskId = ((Number) taskIdValue).longValue();

        // 夹具：把任务最晚结束时间置为过去，模拟已超时（不修改业务代码与审计数据）
        SqlProbe.execute(SqlProbe.Db.CONFIG,
                "update plt_approval_task set deadline = now() - interval '1 day' where id = ?", taskId);

        E2eApi.postUrl(E2eConfig.TIMEOUT_TRIGGER_URL);

        String status = null;
        long deadline = System.currentTimeMillis() + 15_000L;
        while (System.currentTimeMillis() < deadline) {
            Object value = SqlProbe.single(SqlProbe.Db.CONFIG,
                    "select status from plt_approval_task where id = ?", taskId);
            status = value == null ? null : value.toString();
            if (status != null && TIMEOUT_TERMINAL.contains(status)) {
                break;
            }
            sleep(java.time.Duration.ofMillis(500));
        }
        E2eAssertions.assertRule(status != null && TIMEOUT_TERMINAL.contains(status), "《平台能力》10.2 / R-018",
                "超时扫描后任务必须进入超时退回终态", "实际任务状态=" + status
                        + "；请确认触发入口已调用 ApprovalTimeoutJob.scan() 且节点超时策略为退回");
        E2eAssertions.assertRule(!"APPROVING".equals(instanceDetail(instanceId).path("status").asText()),
                "《平台能力》10.2", "超时退回后实例不得停留在审批中",
                "实例状态=" + instanceDetail(instanceId).path("status").asText());
    }
}
