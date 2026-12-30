package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 产品变更提交审批请求。
 */
@Data
public class ChangeSubmitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否已确认存量业务影响（关键要素变更必填） */
    private Boolean confirmStockImpact;
}
