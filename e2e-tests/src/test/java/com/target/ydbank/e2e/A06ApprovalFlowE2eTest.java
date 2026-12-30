package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * 验收链路 6：三级审批流转 → 拒绝与退回 → 重新提交。
 * <p>
 * 对应《附录 E》第 6 条；校验 R-016（提交时快照节点配置）、R-034（状态条件更新）、
 * 《平台能力》10.2（审批通过/拒绝/退回）与 10.3（审批历史留痕）、附录 B.1（申报拒绝回草稿）。
 */
class A06ApprovalFlowE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路6：三级审批、二级拒绝回草稿、退回上一节点、重新提交后通过")
    void threeLevelApprovalRejectReturnAndResubmit() {
        createEnabledFlow("A6", "端到端-申报审批流A6", BIZ_DECLARE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);
        String prodCode = unique("PRD", "A6");
        String prodName = "端到端-审批产品A6";
        long productId = createDraft(prodCode, prodName);
        updateDraft(productId, prodCode, prodName, -1);

        JsonNode firstSubmit = submitDeclare(productId);
        long firstInstanceId = firstSubmit.path("instanceId").asLong();
        E2eAssertions.assertRule(firstInstanceId > 0, "《平台能力》10.1", "提交申报审批",
                "未创建审批实例，无法进入三级审批（产品状态=" + firstSubmit.path("prodStatus").asText() + "）");

        // 1. 初审通过 → 流转至复审（R-016 快照节点顺序）
        Long firstTask = pendingTaskId(firstInstanceId, PRODUCT);
        E2eAssertions.assertRule(firstTask != null, "《平台能力》10.2", "初审待办",
                "实例 " + firstInstanceId + " 无初审待办任务");
        approve(firstTask, "初审通过");
        E2eAssertions.assertEq("复审", instanceDetail(firstInstanceId).path("currentNodeName").asText(), "R-016",
                "初审通过后当前节点必须为复审");

        // 2. 复审拒绝 → 实例拒绝、产品回到草稿（附录 B.1）
        Long secondTask = pendingTaskId(firstInstanceId, PRODUCT);
        E2eAssertions.assertRule(secondTask != null, "《平台能力》10.2", "复审待办",
                "实例 " + firstInstanceId + " 无复审待办任务");
        reject(secondTask, "复审拒绝：要素不满足");
        E2eAssertions.assertEq("REJECTED", instanceDetail(firstInstanceId).path("status").asText(), "《平台能力》10.2",
                "复审拒绝后实例状态必须为拒绝");
        E2eAssertions.assertEq("DRAFT", productStatus(productId), "附录 B.1",
                "申报拒绝后产品状态必须回到草稿");
        E2eAssertions.assertRule(historyActions(firstInstanceId).contains("REJECT"), "《平台能力》10.3",
                "审批历史必须记录拒绝动作", "实际历史=" + historyActions(firstInstanceId));

        // 3. 重新提交 → 初审通过后由复审退回 → 回到初审 → 再次通过至终审通过
        long secondInstanceId = submitDeclare(productId).path("instanceId").asLong();
        E2eAssertions.assertRule(secondInstanceId > 0 && secondInstanceId != firstInstanceId,
                "《平台能力》10.1", "重新提交必须生成新的审批实例", "instanceId=" + secondInstanceId);

        approve(pendingTaskId(secondInstanceId, PRODUCT), "初审通过（重提）");
        returnBack(pendingTaskId(secondInstanceId, PRODUCT), "复审退回：请补充要素");
        JsonNode afterReturn = instanceDetail(secondInstanceId);
        E2eAssertions.assertEq("APPROVING", afterReturn.path("status").asText(), "《平台能力》10.2",
                "退回上一节点后实例必须仍为审批中");
        E2eAssertions.assertEq("初审", afterReturn.path("currentNodeName").asText(), "《平台能力》10.2",
                "退回上一节点后当前节点必须为初审");
        E2eAssertions.assertRule(historyActions(secondInstanceId).contains("RETURN"), "《平台能力》10.3",
                "审批历史必须记录退回动作", "实际历史=" + historyActions(secondInstanceId));

        // 4. 再次逐级通过 → 申报通过
        approveAllLevels(secondInstanceId, PRODUCT);
        E2eAssertions.assertEq("APPROVED", instanceDetail(secondInstanceId).path("status").asText(),
                "《平台能力》10.2", "三级审批全部通过后实例状态必须为通过");
        E2eAssertions.assertEq("DECLARE_APPROVED", productStatus(productId), "附录 B.1",
                "申报审批通过后产品状态必须为申报通过");
    }

    private List<String> historyActions(long instanceId) {
        List<String> actions = new ArrayList<>();
        instanceHistory(instanceId).forEach(node -> actions.add(node.path("action").asText()));
        return actions;
    }
}
