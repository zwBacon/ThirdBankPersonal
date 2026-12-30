package com.target.ydbank.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.target.ydbank.e2e.support.ApiResponse;
import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import com.target.ydbank.e2e.support.E2eConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

/**
 * 验收链路 2：新用户首次登录 → 强制改密 → 重新登录。
 * <p>
 * 对应《附录 E》第 2 条；校验 R-006（首登必须改密、未完成前仅可访问改密接口）、
 * 《安全与认证》7.2（密码策略）与 7.3（令牌）。
 */
class A02FirstLoginPasswordE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路2：首登受限令牌 → 强制改密 → 重新登录")
    void firstLoginMustChangePassword() {
        long roleId = createRole("A2", "端到端-首登角色");
        long orgId = createOrg("A2", "端到端测试机构B");
        long deptId = createDept(orgId, "A2", "端到端测试部门B");
        long positionId = createPosition(deptId, roleId, "A2", "端到端测试岗位B");
        String username = uniqueUsername("a2u");
        createUser(username, "端到端用户B", orgId, deptId, positionId, List.of());

        // 1. 首次登录：返回 firstLogin=true 与受限令牌，不下发 refreshToken（7.1）
        JsonNode firstLogin = login(username, E2eConfig.INITIAL_PASSWORD);
        E2eAssertions.assertEq(true, firstLogin.path("firstLogin").asBoolean(false), "R-006",
                "新用户首次登录必须返回 firstLogin=true");
        E2eAssertions.assertEq(true, firstLogin.path("restricted").asBoolean(false), "R-006",
                "首次登录必须只签发受限令牌（仅可访问改密接口）");
        E2eAssertions.assertRule(!firstLogin.path("refreshToken").isTextual(), "《安全与认证》7.1",
                "首登不得签发 refreshToken", "实际返回了 refreshToken");
        String restrictedToken = firstLogin.path("accessToken").asText();

        // 2. 口令策略（7.2）：弱口令与两次输入不一致均拒绝
        ApiResponse weak = E2eApi.post(E2eApi.Scope.IAM, "/iam/change-password",
                Map.of("username", username, "oldPassword", E2eConfig.INITIAL_PASSWORD,
                        "newPassword", "123456", "confirmPassword", "123456"), restrictedToken,
                E2eApi.idem(runId, "weakPwd", username));
        E2eAssertions.assertBizCode(weak, 20008, "《安全与认证》7.2", "弱口令必须拒绝");
        ApiResponse mismatch = E2eApi.post(E2eApi.Scope.IAM, "/iam/change-password",
                Map.of("username", username, "oldPassword", E2eConfig.INITIAL_PASSWORD,
                        "newPassword", E2eConfig.CHANGED_PASSWORD,
                        "confirmPassword", E2eConfig.CHANGED_PASSWORD + "x"), restrictedToken,
                E2eApi.idem(runId, "mismatchPwd", username));
        E2eAssertions.assertBizCode(mismatch, 20009, "《安全与认证》7.2", "两次输入的新密码不一致必须拒绝");

        // 3. 正确改密后首登标志清除（R-006）
        changePassword(restrictedToken, username, E2eConfig.INITIAL_PASSWORD, E2eConfig.CHANGED_PASSWORD);
        JsonNode secondLogin = login(username, E2eConfig.CHANGED_PASSWORD);
        E2eAssertions.assertEq(false, secondLogin.path("firstLogin").asBoolean(true), "R-006",
                "改密后重新登录不得再标记首次登录");
        E2eAssertions.assertRule(secondLogin.path("refreshToken").isTextual(), "《安全与认证》7.3",
                "非首登必须签发 refreshToken", "实际未返回 refreshToken");
        E2eAssertions.assertRule(secondLogin.path("accessToken").asText().length() > 20,
                "《安全与认证》7.3", "非首登必须签发 accessToken", "accessToken 为空");

        // 4. 旧口令不可再登录（R-007：首登后仅可重置不可修改）
        ApiResponse oldPasswordLogin = loginRaw(username, E2eConfig.INITIAL_PASSWORD);
        E2eAssertions.assertBizCode(oldPasswordLogin, 20004, "R-007", "改密后旧口令必须失效");
    }
}
