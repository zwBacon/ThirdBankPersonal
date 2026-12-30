package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

/**
 * 验收链路 5：新建产品 → 保存草稿 → 续写 → 提交申报审批 → 生成审批单文件。
 * <p>
 * 对应《附录 E》第 5 条；校验 R-023（草稿可改、提交后锁定、代码删除不释放）、
 * R-024（创建时快照字段定义版本）、R-035（写操作幂等键）与《产品中心》11.4。
 */
class A05ProductDeclareE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路5：草稿→续写→提交申报→生成审批单文件→提交后锁定")
    void declareDraftAndSubmit() {
        createEnabledFlow("A5", "端到端-申报审批流A5", BIZ_DECLARE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);

        String prodCode = unique("PRD", "A5");
        String prodName = "端到端-申报产品A5";

        // 1. 新建草稿：字段定义版本随产品固化（R-024）
        long productId = createDraft(prodCode, prodName);
        JsonNode detail = productDetail(productId);
        E2eAssertions.assertEq("DRAFT", detail.path("product").path("prodStatus").asText(), "附录 B.1",
                "新建产品初始状态必须为草稿");
        E2eAssertions.assertRule(detail.path("product").path("fieldVersion").asInt(0) >= 1, "R-024",
                "产品创建时必须快照字段定义版本", "fieldVersion="
                        + detail.path("product").path("fieldVersion"));

        // 2. 续写草稿：补齐申报必填要素（草稿态可反复保存）
        updateDraft(productId, prodCode, prodName, -1);

        // 3. 提交申报：生成审批单文件并启动审批流（11.4）
        JsonNode submitted = submitDeclare(productId);
        long approvalFileId = E2eAssertions.requireField(submitted, "approvalFileId", "《产品中心》11.4",
                "提交申报必须生成审批单文件").asLong();
        E2eAssertions.assertRule(approvalFileId > 0, "《产品中心》11.4", "审批单文件生成",
                "审批单文件 ID 非法：" + approvalFileId);
        long instanceId = E2eAssertions.requireField(submitted, "instanceId", "《产品中心》11.4",
                "提交申报必须启动审批实例").asLong();
        E2eAssertions.assertRule(instanceId > 0, "《产品中心》11.4", "启动申报审批流",
                "审批实例 ID 非法：" + instanceId);

        String status = submitted.path("prodStatus").asText();
        E2eAssertions.assertEq("DECLARE_PENDING", status, "R-017 / 附录 B.1",
                "存在启用中申报模板时产品状态必须为申报待审；若为 PENDING_APPROVAL 说明 PRODUCT 模块无可用模板");

        // 4. 审批单文件可在产品文件管理查询（11.7）
        JsonNode files = productFiles(productId).path("records");
        String expectedFileCode = "PRODUCT_DECLARE_APPROVAL_" + productId;
        boolean found = false;
        for (JsonNode file : files) {
            if (expectedFileCode.equals(file.path("fileCode").asText())) {
                found = true;
                E2eAssertions.assertEq("APPROVAL", file.path("fileType").asText(), "《产品中心》11.7",
                        "审批单文件类型必须为 APPROVAL");
            }
        }
        E2eAssertions.assertRule(found, "《产品中心》11.7", "审批单文件查询",
                "未查询到文件编码 " + expectedFileCode + "，实际=" + files);

        // 5. 提交后代码与内容锁定（R-023）：再次保存草稿必须拒绝
        ApiResponse locked = E2eApi.put(E2eApi.Scope.PRODUCT, "/product/ledger/" + productId + "/draft",
                Map.of("prodCode", prodCode + "X", "prodName", prodName, "currency", "CNY",
                        "fields", completeDeclareFields(prodCode + "X", prodName)), adminToken(),
                E2eApi.idem(runId, "draftLocked", productId));
        E2eAssertions.assertBizCode(locked, 40014, "R-023", "提交后产品代码与内容必须锁定");
    }
}
