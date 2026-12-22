package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum EventTypeEnum {
    DEPOSIT(1, "存款"),
    WITHDRAW(2, "取款"),
    TRANSFER_IN(3, "转入"),
    TRANSFER_OUT(4, "转出"),
    INTEREST(5, "结息"),
    FEE(6, "手续费扣收"),
    REVERSE(7, "冲正");

    private final Integer code;
    private final String desc;

    EventTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}