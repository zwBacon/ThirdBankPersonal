package com.target.ydbank.e2e.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Assertions;

/**
 * 端到端断言工具：所有失败信息均携带「验收链路 / 规则编号 / 步骤 / 实际响应」，
 * 便于直接定位违反了说明书中的哪一条约束。
 */
public final class E2eAssertions {

    private E2eAssertions() {
    }

    /**
     * 断言业务成功（HTTP 200 且 code=200），返回 data 节点。
     */
    public static JsonNode assertOk(ApiResponse response, String rule, String step) {
        if (!response.isOk()) {
            Assertions.fail(failMessage(rule, step, "期望业务成功（HTTP 200 且 code=200）", null, response));
        }
        return response.data();
    }

    /**
     * 断言业务失败码：用于规则校验类断言（如 40002 产品编码已存在）。
     */
    public static void assertBizCode(ApiResponse response, int expectedCode, String rule, String step) {
        if (response.httpStatus() != 200 || response.code() != expectedCode) {
            Assertions.fail(failMessage(rule, step, "期望业务错误码 " + expectedCode, null, response));
        }
    }

    /**
     * 断言网关拦截结果：HTTP 状态码 + 业务错误码 + 提示文案关键字。
     */
    public static void assertGatewayReject(ApiResponse response, int expectedHttpStatus, int expectedCode,
                                           String messageKeyword, String rule, String step) {
        boolean statusOk = response.httpStatus() == expectedHttpStatus;
        boolean codeOk = response.code() == expectedCode;
        String msg = response.message() == null ? "" : response.message();
        boolean keywordOk = messageKeyword == null || msg.contains(messageKeyword);
        if (!statusOk || !codeOk || !keywordOk) {
            Assertions.fail(failMessage(rule, step, String.format(
                    "期望 HTTP %d 且 code=%d 且提示包含「%s」", expectedHttpStatus, expectedCode, messageKeyword),
                    null, response));
        }
    }

    /**
     * 断言相等，失败信息带规则编号。
     */
    public static void assertEq(Object expected, Object actual, String rule, String step) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            Assertions.fail(failMessage(rule, step,
                    String.format("期望值=%s，实际值=%s", expected, actual), null, null));
        }
    }

    /**
     * 断言条件成立，失败信息带规则编号与补充说明。
     */
    public static void assertRule(boolean condition, String rule, String step, String detail) {
        if (!condition) {
            Assertions.fail(failMessage(rule, step, detail, null, null));
        }
    }

    /**
     * 断言数据节点存在且字段非空。
     */
    public static JsonNode requireField(JsonNode data, String field, String rule, String step) {
        if (data == null || !data.hasNonNull(field)) {
            Assertions.fail(failMessage(rule, step, "响应缺少字段 " + field, null, null) + "，数据=" + data);
        }
        return data.get(field);
    }

    private static String failMessage(String rule, String step, String expectation, String extra,
                                      ApiResponse response) {
        StringBuilder builder = new StringBuilder();
        builder.append("【验收失败】").append(rule).append(" | 步骤：").append(step)
                .append(" | 断言：").append(expectation);
        if (extra != null && !extra.isBlank()) {
            builder.append(" | 说明：").append(extra);
        }
        if (response != null) {
            builder.append(" | 实际：").append(response.describe());
        }
        return builder.toString();
    }
}
