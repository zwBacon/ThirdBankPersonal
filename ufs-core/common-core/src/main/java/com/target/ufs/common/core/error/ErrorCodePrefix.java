package com.target.ufs.common.core.error;

/**
 * 错误码前缀（字符串常量，对齐 GATEWAY_SPEC 附录 A 前缀总表）。
 *
 * @author ufs-core
 */
public final class ErrorCodePrefix {

    private ErrorCodePrefix() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 产品中心域。 */
    public static final String P = "P";

    /** 存款中心域。 */
    public static final String D = "D";

    /** 营销中心域。 */
    public static final String M = "M";

    /** 报送中心域。 */
    public static final String R = "R";

    /** 网关域。 */
    public static final String G = "G";
}
