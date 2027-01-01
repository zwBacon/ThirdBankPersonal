package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 验收链路 4：配置产品申报审批流与发行审批流。
 * <p>
 * 对应《附录 E》第 4 条；校验 R-014（固定三节点名称与顺序不可改、至少一个节点）、
 * R-015（同模块同业务类型仅一条启用中模板）、R-021（平台能力数据按 module_code 隔离）。
 */
class A04ApprovalFlowConfigE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路4：配置申报与发行三级审批流，模板归属 PRODUCT 且唯一启用")
    void configureDeclareAndIssueFlows() {
        long approver = adminUserId();

        long declareFlowId = createEnabledFlow("A4D", "端到端-产品申报审批流", BIZ_DECLARE,
                List.of(approver, approver, approver), PRODUCT);
        long issueFlowId = createEnabledFlow("A4I", "端到端-产品发行审批流", BIZ_ISSUE,
                List.of(approver, approver, approver), PRODUCT);

        assertThreeFixedNodes(declareFlowId, "申报审批流");
        assertThreeFixedNodes(issueFlowId, "发行审批流");

        // R-015：同一模块同一业务类型仅允许一条启用中的模板
        long secondFlowId = E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/flow",
                        Map.of("flowName", "端到端-重复申报审批流", "bizType", BIZ_DECLARE,
                                "moduleCode", PRODUCT),
                        adminToken(), E2eApi.idem(runId, "flowDup", "second")),
                "R-015", "新增重复申报审批流模板").asLong();
        saveNodes(secondFlowId, approver);
        ApiResponse enableDuplicated = E2eApi.post(E2eApi.Scope.CONFIG,
                "/config/platform/approval/flow/" + secondFlowId + "/enable?moduleCode=" + PRODUCT, null, adminToken(),
                E2eApi.idem(runId, "flowDupEnable", secondFlowId));
        E2eAssertions.assertBizCode(enableDuplicated, 31021, "R-015",
                "同模块同业务类型第二条启用模板必须拒绝");
    }

    private void assertThreeFixedNodes(long flowId, String flowLabel) {
        JsonNode detail = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/flow/" + flowId + "?moduleCode=" + PRODUCT, adminToken()),
                "R-014", "查询" + flowLabel + "详情");
        JsonNode nodes = detail.path("nodes");
        E2eAssertions.assertEq(3, nodes.size(), "R-014", flowLabel + "必须保留固定三节点");
        String[] expected = {"初审", "复审", "终审"};
        for (int i = 0; i < expected.length; i++) {
            E2eAssertions.assertEq(expected[i], nodes.get(i).path("nodeName").asText(), "R-014",
                    flowLabel + "第 " + (i + 1) + " 个节点名称必须为「" + expected[i] + "」且顺序不可改");
            E2eAssertions.assertEq(i + 1, nodes.get(i).path("nodeSeq").asInt(), "R-014",
                    flowLabel + "节点顺序号必须从 1 递增");
        }
        E2eAssertions.assertEq("ENABLED", detail.path("status").asText(), "《平台能力》10.1",
                flowLabel + "启用后状态必须为 ENABLED");
    }

    private void saveNodes(long flowId, long approverId) {
        String[] names = {"初审", "复审", "终审"};
        List<Map<String, Object>> nodes = new java.util.ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("nodeName", names[i]);
            node.put("resolverType", "SPECIFIED");
            node.put("approverId", approverId);
            node.put("delegateUserId", DELEGATE_USER_ID);
            node.put("backStrategy", i == 0 ? "TERMINATE" : "PREV_NODE");
            node.put("opinionRequired", 0);
            node.put("timeoutStrategy", "REMIND_BACK");
            node.put("timeoutWorkdays", 1);
            nodes.add(node);
        }
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.CONFIG,
                        "/config/platform/approval/flow/" + flowId + "/nodes",
                        Map.of("moduleCode", PRODUCT, "nodes", nodes),
                        adminToken(), E2eApi.idem(runId, "flowNodesDup", flowId)),
                "R-014", "编排重复模板节点");
    }
}
