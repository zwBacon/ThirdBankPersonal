package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 验收链路 7：申报通过 → 发行信息补充 → 完整性校验 → 异步生成附件 → 提交发行审批 → 通过。
 * <p>
 * 对应《附录 E》第 7 条；校验 R-025（完整性校验按必填清单）、R-026（必需附件齐备才可提交）、
 * R-028（提交后同步创建异步批次任务）与《产品中心》11.5 / 11.6 / 11.7。
 */
class A07IssueAttachmentE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路7：发行补充→完整性校验→异步生成附件→发行三级审批通过")
    void issueSupplementAttachmentAndApproval() {
        createEnabledFlow("A7I", "端到端-发行审批流A7", BIZ_ISSUE,
                List.of(adminUserId(), adminUserId(), adminUserId()), PRODUCT);
        long productId = declareApprovedProduct("A7", "端到端-发行产品A7");

        // 1. 发行信息补充（11.5）：保存后回显保存的字段
        saveIssue(productId, -1);
        JsonNode issueInfo = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/issue/" + productId, adminToken()), "《产品中心》11.5", "回显发行信息");
        E2eAssertions.assertRule(issueInfo.path("groups").size() > 0, "《产品中心》11.5", "发行信息回显",
                "发行分组字段为空，返回=" + issueInfo);
        E2eAssertions.assertEq(true, issueInfo.path("baseInfoLocked").asBoolean(false), "R-027",
                "申报通过后发行页面的申报基础信息必须锁定不可改");

        // 2. 完整性校验（R-025）：按发行阶段必填清单返回缺失项
        JsonNode completeness = completeness(productId);
        E2eAssertions.assertEq(true, completeness.path("complete").asBoolean(false), "R-025",
                "补充必填项后完整性校验必须通过，未完成项=" + completeness.path("items"));
        E2eAssertions.assertRule(completeness.path("totalCount").asInt(0) > 0, "R-025",
                "完整性校验必须返回校验项总数", "totalCount=" + completeness.path("totalCount"));

        // 3. 一键异步生成附件（R-028）：返回批次并进入终态
        JsonNode batch = generateAllAttachments(productId);
        long batchId = E2eAssertions.requireField(batch, "id", "R-028", "一键生成返回批次 ID").asLong();
        JsonNode finished = awaitBatch(productId, batchId);
        String batchStatus = finished.path("status").asText();
        E2eAssertions.assertRule(!"FAILED".equals(batchStatus), "R-028", "附件生成批次不得全部失败",
                "批次状态=FAILED，明细=" + finished.path("details")
                        + "；请按《产品中心》11.6 配置可生成文档模板并绑定取数脚本");
        E2eAssertions.assertRule(finished.path("details").size() > 0, "R-028",
                "附件生成批次必须返回逐项明细", "明细为空，批次=" + finished);

        // 4. 生成结果回写产品文件（11.7）
        JsonNode files = productFiles(productId).path("records");
        boolean hasAttachment = false;
        for (JsonNode file : files) {
            if ("ATTACHMENT".equals(file.path("fileType").asText())) {
                hasAttachment = true;
                break;
            }
        }
        E2eAssertions.assertRule(hasAttachment, "《产品中心》11.7", "附件生成结果",
                "产品文件管理未出现 ATTACHMENT 类型文件，实际=" + files);

        // 5. 提交发行审批 → 三级审批通过（11.5 / 附录 B.1）
        JsonNode submitted = submitIssue(productId);
        E2eAssertions.assertEq("ISSUE_PENDING", submitted.path("prodStatus").asText(), "附录 B.1",
                "提交发行审批后产品状态必须为发行待审");
        long instanceId = E2eAssertions.requireField(submitted, "instanceId", "《产品中心》11.5",
                "提交发行审批必须返回审批实例").asLong();
        approveAllLevels(instanceId, PRODUCT);
        E2eAssertions.assertEq("ISSUE_APPROVED", productStatus(productId), "附录 B.1",
                "发行审批通过后产品状态必须为发行通过");
    }
}
