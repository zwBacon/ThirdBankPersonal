package com.target.ydbank.iam.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;

import java.util.regex.Pattern;

/**
 * 密码策略校验。
 * <p>
 * 依据《安全与认证》7.2：长度 8–20 位，必须包含大写字母、小写字母、数字、符号；不得与用户名相同。
 */
public final class PasswordPolicy {

    private static final int MIN_LENGTH = 8;

    private static final int MAX_LENGTH = 20;

    private static final Pattern UPPER_CASE = Pattern.compile("[A-Z]");

    private static final Pattern LOWER_CASE = Pattern.compile("[a-z]");

    private static final Pattern DIGIT = Pattern.compile("\\d");

    private static final Pattern SYMBOL = Pattern.compile("[^A-Za-z0-9]");

    private PasswordPolicy() {
    }

    /**
     * 校验密码是否符合策略，不符合时抛出 {@link ErrorCode#PASSWORD_POLICY_VIOLATION}。
     */
    public static void validate(String username, String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            throw new BizException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
        if (!UPPER_CASE.matcher(password).find()
                || !LOWER_CASE.matcher(password).find()
                || !DIGIT.matcher(password).find()
                || !SYMBOL.matcher(password).find()) {
            throw new BizException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
        if (username != null && password.equalsIgnoreCase(username)) {
            throw new BizException(ErrorCode.PASSWORD_POLICY_VIOLATION);
        }
    }
}
