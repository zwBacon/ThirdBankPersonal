package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * 验收链路 3：按角色授权 → 菜单与按钮按授权显隐 → 越权访问被拦截并给出正确提示。
 * <p>
 * 对应《附录 E》第 3 条；校验 R-009（岗位角色与附加角色并集）、R-010（授权原子单位为权限码）、
 * 《安全与认证》7.5（无权限 403、接口不存在 404 的提示文案）。
 */
class A03RbacVisibilityE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路3：授权后菜单与按钮显隐正确，越权访问返回 403/404 与正确提示")
    void roleGrantControlsMenuAndButtons() {
        // 1. 仅授予「产品台账」页面与「产品台账列表查询」权限码，不授予新增/提交等按钮权限
        long roleId = createRole("A3", "端到端-产品台账只读角色");
        grantRole(roleId, List.of(menuId(PRODUCT, "PRODUCT_LEDGER")),
                List.of("PRODUCT_LEDGER_LIST"), List.of(PRODUCT));

        long orgId = createOrg("A3", "端到端测试机构C");
        long deptId = createDept(orgId, "A3", "端到端测试部门C");
        long positionId = createPosition(deptId, roleId, "A3", "端到端测试岗位C");
        String username = uniqueUsername("a3u");
        createUser(username, "端到端用户C", orgId, deptId, positionId, List.of());
        firstLoginAndChange(username);

        JsonNode loginData = login(username, "E2eUser@123456");

        // 2. 菜单显隐：仅出现被授权页面，未授权页面不下发（9.1）
        List<String> menuCodes = flattenMenuCodes(loginData.path("menus"));
        E2eAssertions.assertRule(menuCodes.contains("PRODUCT_LEDGER"), "R-010",
                "菜单显隐：被授权页面必须可见", "可见菜单=" + menuCodes);
        E2eAssertions.assertRule(!menuCodes.contains("PRODUCT_CREATE_NEW"), "R-010",
                "菜单显隐：未授权页面不得下发", "可见菜单=" + menuCodes);

        // 3. 按钮显隐：权限码集合即按钮授权原子单位（R-010）
        List<String> permissions = new ArrayList<>();
        loginData.path("permissions").forEach(node -> permissions.add(node.asText()));
        E2eAssertions.assertRule(permissions.contains("PRODUCT_LEDGER_LIST"), "R-010",
                "按钮显隐：已授权按钮权限码必须下发", "权限码=" + permissions);
        E2eAssertions.assertRule(!permissions.contains("PRODUCT_DECLARE_CREATE")
                        && !permissions.contains("PRODUCT_DECLARE_SUBMIT")
                        && !permissions.contains("PRODUCT_CHANGE_SUBMIT"), "R-010",
                "按钮显隐：未授权的新增/提交/变更按钮权限码不得下发", "权限码=" + permissions);

        String userToken = loginToken(username, "E2eUser@123456");

        // 4. 越权访问拦截：无权限返回 403 并提示前往配置中心角色管理（7.5）
        E2eAssertions.assertGatewayReject(E2eApi.get(E2eApi.Scope.GATEWAY, "/config/org/tree", userToken),
                403, 21001, "配置中心角色管理", "《安全与认证》7.5", "越权访问机构树必须返回 403 与配置提示");

        // 5. 接口不存在返回 404（7.5）
        E2eAssertions.assertGatewayReject(E2eApi.get(E2eApi.Scope.GATEWAY, "/iam/not-exists", userToken),
                404, 21002, "接口不存在", "《安全与认证》7.5", "不存在的接口必须返回 404");
    }

    private List<String> flattenMenuCodes(JsonNode nodes) {
        List<String> codes = new ArrayList<>();
        collect(nodes, codes);
        return codes;
    }

    private void collect(JsonNode nodes, List<String> codes) {
        if (nodes == null || !nodes.isArray()) {
            return;
        }
        for (JsonNode node : nodes) {
            codes.add(node.path("menuCode").asText());
            collect(node.path("children"), codes);
        }
    }
}
