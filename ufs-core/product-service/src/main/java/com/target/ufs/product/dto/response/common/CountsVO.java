package com.target.ufs.product.dto.response.common;

import lombok.Data;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统一计数响应包装（v2.1 文档 3.1.12 / 3.9.9 / 3.12.6 / 3.13.2 / 3.23.8 / 3.27.3）
 * 序列化为 {code,success,data:{counts:{ALL:"10",...}}}
 */
@Data
public class CountsVO {

    private Map<String, String> counts;

    public static CountsVO of(Map<String, Long> map) {
        CountsVO vo = new CountsVO();
        Map<String, String> counts = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((k, v) -> counts.put(k, v == null ? "0" : String.valueOf(v)));
        }
        vo.setCounts(counts);
        return vo;
    }

    public static CountsVO empty() {
        CountsVO vo = new CountsVO();
        vo.setCounts(Collections.emptyMap());
        return vo;
    }
}