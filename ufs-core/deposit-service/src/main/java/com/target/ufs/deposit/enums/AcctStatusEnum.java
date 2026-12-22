package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum AcctStatusEnum {
    NORMAL(1, "正常"),
    FROZEN(2, "冻结"),
    CLOSED(3, "销户"),
    DORMANT(4, "休眠");

    private final Integer code;
    private final String desc;

    AcctStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}