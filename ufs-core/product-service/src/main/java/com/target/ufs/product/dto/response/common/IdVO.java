package com.target.ufs.product.dto.response.common;

import lombok.Data;

/**
 * 统一 ID 响应包装（v2.1 文档 1.4：新增/复制/实例化返回主键统一字段名 id）
 * 用于替代所有 Result<Long> 型返回，序列化为 {code,success,data:{id:"1"}}
 */
@Data
public class IdVO {

    private String id;

    public static IdVO of(Long id) {
        IdVO vo = new IdVO();
        vo.setId(id == null ? null : String.valueOf(id));
        return vo;
    }

    public static IdVO of(String id) {
        IdVO vo = new IdVO();
        vo.setId(id);
        return vo;
    }
}