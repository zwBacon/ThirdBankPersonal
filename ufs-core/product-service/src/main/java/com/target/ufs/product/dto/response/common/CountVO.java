package com.target.ufs.product.dto.response.common;

import lombok.Data;

/**
 * 单值计数响应包装（v2.1 文档 3.15.4 生成到期预警记录）
 * 序列化为 {code,success,data:{count:"10"}}
 *
 * 与 CountsVO 区分：CountVO 是单个数值，CountsVO 是 Map（多状态计数）
 */
@Data
public class CountVO {

    private String count;

    public static CountVO of(Integer count) {
        CountVO vo = new CountVO();
        vo.setCount(count == null ? "0" : String.valueOf(count));
        return vo;
    }

    public static CountVO of(Long count) {
        CountVO vo = new CountVO();
        vo.setCount(count == null ? "0" : String.valueOf(count));
        return vo;
    }
}