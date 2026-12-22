package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum TransferFlagEnum {
    ALLOW_IN_OUT(1, "可转入可转出"),
    ALLOW_IN_ONLY(2, "仅可转入"),
    ALLOW_OUT_ONLY(3, "仅可转出"),
    NO_TRANSFER(4, "不可转入转出");

    private final Integer code;
    private final String desc;

    TransferFlagEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}