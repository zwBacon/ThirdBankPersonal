package com.target.ufs.customer.common;

import lombok.Data;

@Data
public class Result<T> {
    private Integer code;
    private String msg;
    private T data;

    private Result(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(CustomerConstants.SUCCESS_CODE, CustomerConstants.SUCCESS_MSG, data);
    }

    public static <T> Result<T> success(String msg, T data) {
        return new Result<>(CustomerConstants.SUCCESS_CODE, msg, data);
    }

    public static <T> Result<T> error(String msg) {
        return new Result<>(CustomerConstants.ERROR_CODE, msg, null);
    }

    public static <T> Result<T> error(Integer code, String msg) {
        return new Result<>(code, msg, null);
    }
}