package com.target.ufs.deposit.enums;

import lombok.Getter;

@Getter
public enum ProcStatusEnum {
    PENDING(1, "待处理"),
    SUCCESS(2, "处理成功"),
    FAILED(3, "处理失败"),
    REVERSED(4, "已冲正");

    private final Integer code;
    private final String desc;

    ProcStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

}