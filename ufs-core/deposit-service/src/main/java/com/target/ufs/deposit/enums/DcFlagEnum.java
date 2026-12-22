package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum DcFlagEnum {
    D("D", "借方/支出"),
    C("C", "贷方/收入");

    private final String code;
    private final String desc;

    DcFlagEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}