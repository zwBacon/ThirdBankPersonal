package com.target.ydbank.e2e;

import com.target.ydbank.e2e.support.E2eApi;
import com.target.ydbank.e2e.support.E2eAssertions;
import com.target.ydbank.e2e.support.SqlProbe;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 验收链路 11：全链路审计记录完整、权限变更即时生效。
 * <p>
 * 对应《附录 E》第 11 条；校验 R-039（权限变更即时生效，无需重新登录）、
 * R-040（审计只增不改不删）与《安全与认证》7.11 / 《平台能力》10.4。
 */
class A11AuditAndPermissionEffectE2eTest extends E2eSupport {

    @Test
    @DisplayName("链路11：授权/回收即时生效，认证、配置与网关访问均留痕")
    void permissionChangesTakeEffectImmediatelyAndAuditTrailIsComplete() {
        long roleId = createRole("A11", "端到端-权限即时生效角色");
        grantRole(roleId, List.of(), List.of(), List.of(CONFIG));
        long orgId = createOrg("A11", "端到端测试机构K");
        long deptId = createDept(orgId, "A11", "端到端测试部门K");
        long positionId = createPosition(deptId, roleId, "A11", "端到端测试岗位K");
        String username = uniqueUsername("a11u");
        long userId = createUser(username, "端到端权限用户K", orgId, deptId, positionId, List.of());
        String token = firstLoginAndChange(username);
        String secondLoginToken = loginToken(username, "E2eUser@123456");

        // 1. 未授权时越权访问被拦截（R-010 / 7.5）
        E2eAssertions.assertGatewayReject(E2eApi.get(E2eApi.Scope.GATEWAY, "/config/org/tree", token),
                403, 21001, "配置中心角色管理", "R-010", "未授权时访问机构树必须被拦截");

        // 2. 授权后同一令牌立即生效（R-039）
        grantRole(roleId, List.of(), List.of("CONFIG_ORG_TREE"), List.of(CONFIG));
        E2eAssertions.assertRule(awaitAccess(secondLoginToken, 200), "R-039",
                "授权后无需重新登录即应立即生效",
                "10 秒内 /config/org/tree 始终未返回 200（请确认网关权限缓存经 Redis 发布订阅刷新）");

        // 3. 回收权限后同一令牌立即失效（R-039）
        grantRole(roleId, List.of(), List.of(), List.of(CONFIG));
        E2eAssertions.assertRule(awaitAccess(secondLoginToken, 403), "R-039",
                "回收权限后无需重新登录即应立即失效", "10 秒内 /config/org/tree 始终未返回 403");

        // 4. 认证审计留痕（R-040）：登录日志 + 认证审计日志
        SqlProbe.requireConfigured(SqlProbe.Db.IAM);
        long loginLog = SqlProbe.count(SqlProbe.Db.IAM,
                "select count(*) from iam_login_log where username = ?", username);
        E2eAssertions.assertRule(loginLog >= 2, "R-040 / 《安全与认证》7.11",
                "iam_login_log 必须记录每次登录结果（含首次与改密后登录）", "实际记录数=" + loginLog);
        long passwordAudit = SqlProbe.count(SqlProbe.Db.IAM,
                "select count(*) from iam_audit_log where operator_id = ? and operate_type = 'CHANGE_PASSWORD'",
                userId);
        E2eAssertions.assertRule(passwordAudit > 0, "R-040 / R-006",
                "iam_audit_log 必须记录改密操作", "实际记录数=" + passwordAudit);

        // 5. 配置中心审计留痕（R-040）：授权操作必须留痕
        SqlProbe.requireConfigured(SqlProbe.Db.CONFIG);
        long grantAudit = SqlProbe.count(SqlProbe.Db.CONFIG,
                "select count(*) from sys_audit_log where operator_id = ? and operate_type in ('GRANT','UPDATE')",
                adminUserId());
        E2eAssertions.assertRule(grantAudit > 0, "R-040", "sys_audit_log 必须记录角色授权操作",
                "实际记录数=" + grantAudit);

        // 6. 网关访问审计留痕（R-040）：被拦截的越权请求同样记录
        if (SqlProbe.configured(SqlProbe.Db.GATEWAY)) {
            long accessLog = SqlProbe.count(SqlProbe.Db.GATEWAY,
                    "select count(*) from gw_access_log where user_id = ? and request_path = '/config/org/tree'",
                    userId);
            E2eAssertions.assertRule(accessLog > 0, "R-040", "gw_access_log 必须记录被拦截的越权访问",
                    "实际记录数=" + accessLog);
        }
    }

    private boolean awaitAccess(String token, int expectedStatus) {
        long deadline = System.currentTimeMillis() + 10_000L;
        while (System.currentTimeMillis() < deadline) {
            int status = E2eApi.get(E2eApi.Scope.GATEWAY, "/config/org/tree", token).httpStatus();
            if (status == expectedStatus) {
                return true;
            }
            sleep(java.time.Duration.ofMillis(300));
        }
        return false;
    }
}
