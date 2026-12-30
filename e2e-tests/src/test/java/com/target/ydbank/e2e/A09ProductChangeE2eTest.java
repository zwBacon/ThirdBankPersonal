package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 验收链路 9：发起产品变更 → 审批 → 生效 → 版本与前后值可追溯。
 * <p>
 * 对应《附录 E》第 9 条；校验 R-029（变更字段类型与影响校验）、R-030（版本号递增、前后值留存）、
 * R-031（生效方式：立即生效/指定日期）、R-034（审批状态条件更新）与《产品中心》11.10。
 */
class A09ProductChangeE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路9：上架产品发起变更→比较视图→审批通过→生效→版本与前后值可追溯")
    void productChangeLifecycle() {
        long productId = issueApprovedProduct("A9", "端到端-变更产品A9");
        String channelCode = unique("CH", "A9");
        String orgCode = unique("ORG", "A9");
        configureChannel(productId, channelCode);
        saveSaleOrg(productId, orgCode);
        shelf(productId);
        E2eAssertions.assertEq("ON_SHELF", productStatus(productId), "R-033", "变更前产品必须为已上架");

        // 1. 发起变更（11.10）：选择生效方式为指定日期（R-031）
        long versionId = E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT,
                        "/product/change/" + productId,
                        Map.of("changeReason", "端到端测试：调整执行利率",
                                "effectiveDate", LocalDate.now().plusDays(1).toString()),
                        adminToken(), E2eApi.idem(runId, "changeInit", productId)),
                "《产品中心》11.10", "发起产品变更").asLong();
        E2eAssertions.assertRule(versionId > 0, "《产品中心》11.10", "发起产品变更", "未返回变更版本 ID");

        // 2. 维护变更内容（R-029）：执行利率属关键影响字段，提交时需确认影响
        E2eAssertions.assertOk(E2eApi.put(E2eApi.Scope.PRODUCT, "/product/change/" + versionId + "/items",
                        List.of(field("execRate", "2.50000000")), adminToken(),
                        E2eApi.idem(runId, "changeItems", versionId)),
                "R-029", "维护变更项：execRate");

        // 3. 比较视图（R-030）：必须给出变更前后值
        JsonNode compare = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/change/" + versionId + "/compare", adminToken()),
                "R-030", "变更前后值比较视图");
        JsonNode items = compare.path("items");
        E2eAssertions.assertRule(items.size() == 1, "R-030", "比较视图必须包含 1 个变更项",
                "实际变更项=" + items);
        E2eAssertions.assertEq("execRate", items.get(0).path("fieldCode").asText(), "R-030",
                "比较视图字段编码必须为 execRate");
        E2eAssertions.assertEq(0, new BigDecimal(items.get(0).path("afterValue").asText("0"))
                        .compareTo(new BigDecimal("2.5")), "R-030",
                "比较视图必须返回变更后值 2.5，实际=" + items.get(0).path("afterValue").asText());

        // 4. 提交变更审批（R-029：关键字段需确认影响）
        E2eAssertions.assertOk(E2eApi.post(E2eApi.Scope.PRODUCT, "/product/change/" + versionId + "/submit",
                        Map.of("confirmStockImpact", true), adminToken(), E2eApi.idem(runId, "changeSubmit", versionId)),
                "R-029", "提交产品变更审批");
        JsonNode versionDetail = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/change/" + versionId, adminToken()),
                "《产品中心》11.10", "查询变更版本详情");
        long instanceId = E2eAssertions.requireField(versionDetail, "instanceId", "《产品中心》11.10",
                "变更提交后必须关联审批实例").asLong();
        E2eAssertions.assertEq("ON_SHELF", productStatus(productId), "附录 B.1",
                "变更审批中产品仍应保持已上架（以生效版本对外）");

        // 5. 三级审批通过 → 变更生效（R-031）
        approveAllLevels(instanceId, PRODUCT);
        E2eAssertions.assertEq("ON_SHELF", productStatus(productId), "附录 B.1",
                "变更生效后产品必须保持已上架");

        JsonNode effective = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/change/" + versionId, adminToken()),
                "《产品中心》11.10", "变更生效后查询版本详情");
        E2eAssertions.assertEq("EFFECTIVE", effective.path("changeStatus").asText(), "R-031 / R-030",
                "审批通过后变更状态必须为已生效");
        E2eAssertions.assertRule(effective.path("versionNo").asInt(0) >= 1, "R-030",
                "生效后必须生成递增版本号", "versionNo=" + effective.path("versionNo"));
        E2eAssertions.assertRule(effective.path("items").size() > 0, "R-030",
                "版本明细必须留存变更前后值", "items=" + effective.path("items"));
        E2eAssertions.assertEq(0, new BigDecimal(effective.path("items").get(0).path("afterValue").asText("0"))
                        .compareTo(new BigDecimal("2.5")), "R-030",
                "版本明细变更后值必须为 2.5，实际=" + effective.path("items").get(0).path("afterValue").asText());
        E2eAssertions.assertRule(effective.path("items").get(0).path("beforeValue").asText().length() > 0, "R-030",
                "版本明细必须留存变更前值", "beforeValue 为空");

        // 6. 产品要素已按新版本对外（11.9）
        BigDecimal execRate = new BigDecimal(productDetail(productId).path("product").path("execRate").asText("0"));
        E2eAssertions.assertEq(0, execRate.compareTo(new BigDecimal("2.5")), "R-030 / 《产品中心》11.9",
                "变更生效后产品执行利率必须为 2.5");
    }
}
