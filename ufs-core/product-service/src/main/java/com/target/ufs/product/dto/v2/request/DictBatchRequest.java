package com.target.ufs.product.dto.v2.request;

import lombok.Data;

import java.util.List;

/**
 * T05：字典批量查询入参（契约 §2.7）。
 *
 * <p>{@code types} 为空时返回本轮新增的 3 个字典。</p>
 */
@Data
public class DictBatchRequest {

    private List<String> typeCodes;
}
