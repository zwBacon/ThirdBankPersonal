package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 发行信息完整性判定结果。
 * <p>
 * 依据 R-025：完整性由产品类型字段定义的必填清单与校验规则共同判定，
 * 未完成项逐项返回供页面可视化展示。
 */
@Data
public class IssueCompletenessVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否完整 */
    private boolean complete;

    /** 应校验字段总数 */
    private int totalCount;

    /** 已满足字段数 */
    private int completedCount;

    /** 未完成项 */
    private List<IssueIncompleteItemVO> items;
}
