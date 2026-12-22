package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum AcctClassEnum {
    CURRENT(1, "活期"),
    FIXED(2, "定期"),
    NOTICE(3, "通知存款"),
    MONEY_MARKET(4, "货币基金");

    private final Integer code;
    private final String desc;

    AcctClassEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}