package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 验收链路 8：产品上架 → 可售产品视图可见 → 对外只读契约可返回产品要素。
 * <p>
 * 对应《附录 E》第 8 条；校验 R-033（上架条件：发行通过 + 可售机构 + 已发布渠道）、
 * 《产品中心》11.8 / 11.9 与 R-036（业务系统仅通过只读契约消费产品要素）。
 */
class A08ShelfAndSaleViewE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路8：渠道发布+可售机构+上架→可售视图可见→内部只读契约返回产品要素")
    void shelfProductAndExposeSaleView() {
        long productId = issueApprovedProduct("A8", "端到端-上架产品A8");
        String channelCode = unique("CH", "A8");
        String orgCode = unique("ORG", "A8");

        // 1. 配置并发布销售渠道、配置可售机构（11.8）
        configureChannel(productId, channelCode);
        saveSaleOrg(productId, orgCode);

        // 2. 上架（R-033）：状态必须切换为已上架
        shelf(productId);
        JsonNode shelfStatus = shelfStatus(productId);
        E2eAssertions.assertEq("ON_SHELF", shelfStatus.path("shelfStatus").asText(), "R-033",
                "上架后上下架状态必须为 ON_SHELF");
        E2eAssertions.assertEq("ON_SHELF", shelfStatus.path("prodStatus").asText(), "R-033 / 附录 B.1",
                "上架后产品状态必须为已上架");

        // 3. 可售产品视图可见（11.9）：按渠道 + 机构查询必须命中
        JsonNode salePage = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.PRODUCT,
                        "/product/sale?channelCode=" + channelCode + "&orgCode=" + orgCode
                                + "&pageNum=1&pageSize=50", adminToken()),
                "《产品中心》11.9", "可售产品视图查询");
        boolean visible = false;
        for (JsonNode record : salePage.path("records")) {
            if (record.path("id").asLong() == productId) {
                visible = true;
                E2eAssertions.assertRule(record.path("prodName").asText().length() > 0,
                        "《产品中心》11.9", "可售视图产品要素", "prodName 为空：" + record);
            }
        }
        E2eAssertions.assertRule(visible, "《产品中心》11.9", "可售产品视图",
                "已上架产品未出现在可售视图，productId=" + productId + "，返回=" + salePage);

        // 4. 对外只读契约（R-036）：内部接口按产品 ID 返回产品要素
        String contractUrl = E2eApi.productInternalBaseUrl() + "/product/internal/sale/" + productId;
        JsonNode contract = E2eAssertions.assertOk(E2eApi.getUrl(contractUrl), "《产品中心》11.9 / R-036",
                "只读契约返回产品要素");
        E2eAssertions.assertEq(productId, contract.path("productId").asLong(), "《产品中心》11.9",
                "只读契约返回的产品要素必须与上架产品一致");
        String detailProdCode = productDetail(productId).path("product").path("prodCode").asText();
        E2eAssertions.assertEq(detailProdCode, contract.path("prodCode").asText(), "《产品中心》11.9",
                "只读契约返回的产品代码必须与产品一致（产品代码由系统生成，R-023）");
        String[] requiredElements = {"prodName", "prodTypeCode", "currency", "execRate", "termValue", "termUnit"};
        for (String element : requiredElements) {
            E2eAssertions.assertRule(contract.hasNonNull(element), "《产品中心》11.9",
                    "只读契约产品要素完整性", "缺少要素 " + element + "，返回=" + contract);
        }
        boolean channelExposed = false;
        for (JsonNode code : contract.path("channelCodes")) {
            if (channelCode.equals(code.asText())) {
                channelExposed = true;
            }
        }
        E2eAssertions.assertRule(channelExposed, "《产品中心》11.9", "只读契约必须标记已发布渠道",
                "channelCodes=" + contract.path("channelCodes"));
    }
}
