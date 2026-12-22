package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 渠道状态（三维之一）。中文走字典 CHANNEL_STATUS。 */
@Getter
public enum ChannelStatusEnum {

    NOT_LISTED("NOT_LISTED"),
    LISTED("LISTED"),
    UNLISTED("UNLISTED");

    private final String code;

    ChannelStatusEnum(String code) { this.code = code; }

    public static ChannelStatusEnum of(String code) {
        for (ChannelStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }
}
