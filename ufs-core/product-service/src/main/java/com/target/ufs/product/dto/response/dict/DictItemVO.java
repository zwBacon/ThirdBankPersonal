package com.target.ufs.product.dto.response.dict;

import lombok.Data;

@Data
public class DictItemVO {
    private String code;
    private String label;
    private String value;
    private String extra;
}