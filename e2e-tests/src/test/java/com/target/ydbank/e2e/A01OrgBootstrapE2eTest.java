package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 验收链路 1：admin 登录 → 建立机构、部门、岗位、角色、用户。
 * <p>
 * 对应《附录 E》第 1 条；校验规则 R-001（机构代码唯一）、R-003（部门内岗位名称唯一）、
 * R-005（用户四要素齐全）与《组织结构》8.1~8.5。
 */
class A01OrgBootstrapE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路1：超级管理员建立机构/部门/岗位/角色/用户")
    void bootstrapOrganization() {
        // 1. 角色先行：岗位必须绑定一个岗位角色（8.3）
        long roleId = createRole("A1", "端到端-组织管理员角色");
        grantRole(roleId, List.of(menuId(CONFIG, "CONFIG_ORG_ORG")),
                List.of("CONFIG_ORG_QUERY", "CONFIG_ORG_CREATE"), List.of(CONFIG));

        // 2. 机构 → 部门 → 岗位（8.1 / 8.2 / 8.3）
        long orgId = createOrg("A1", "端到端测试机构A");
        long deptId = createDept(orgId, "A1", "端到端测试部门A");
        long positionId = createPosition(deptId, roleId, "A1", "端到端测试岗位A");

        // 3. 用户四要素齐全（R-005 / 8.5）
        String username = uniqueUsername("a1u");
        long userId = createUser(username, "端到端用户A", orgId, deptId, positionId, List.of());
        JsonNode user = E2eAssertions.assertOk(E2eApi.get(E2eApi.Scope.CONFIG,
                        "/config/org/user/" + userId, adminToken()),
                "R-005", "查询新建用户详情");
        E2eAssertions.assertEq(orgId, user.path("orgId").asLong(), "R-005", "用户机构必须为指定机构");
        E2eAssertions.assertEq(deptId, user.path("deptId").asLong(), "R-005", "用户部门必须为指定部门");
        E2eAssertions.assertEq(positionId, user.path("positionId").asLong(), "R-005", "用户岗位必须为指定岗位");

        // 4. 机构代码全局唯一（R-001）：重复代码必须拒绝
        String duplicatedCode = unique("ORG", "A1");
        ApiResponse duplicate = E2eApi.post(E2eApi.Scope.CONFIG, "/config/org",
                java.util.Map.of("orgCode", duplicatedCode, "orgName", "端到端测试机构A-重复", "orgType", "INTERNAL"),
                adminToken(), E2eApi.idem(runId, "orgDup", duplicatedCode));
        E2eAssertions.assertBizCode(duplicate, 30007, "R-001", "机构代码重复必须拒绝");

        // 5. 同一部门下岗位名称唯一（R-003）
        ApiResponse duplicatedPosition = E2eApi.post(E2eApi.Scope.CONFIG, "/config/org/position",
                java.util.Map.of("positionCode", unique("POS", "A1DUP"), "positionName", "端到端测试岗位A",
                        "deptId", deptId, "roleId", roleId), adminToken(),
                E2eApi.idem(runId, "posDup", deptId));
        E2eAssertions.assertBizCode(duplicatedPosition, 30016, "R-003", "同一部门下岗位名称重复必须拒绝");
    }
}
