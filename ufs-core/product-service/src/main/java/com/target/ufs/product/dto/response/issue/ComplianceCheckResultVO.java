package com.target.ufs.product.dto.response.issue;

import lombok.Data;

import java.util.List;

/**
 * 文档 3.9.8 触发合规检查 - 返回结果
 * 字段名与 v2.1 文档严格对齐
 */
@Data
public class ComplianceCheckResultVO {

    /** PASS / FAIL */
    private String result;

    /** 检查时间（23 位 yyyy-MM-dd HH:mm:ss:SSS） */
    private String checkedAt;

    /** 提示信息 */
    private String message;

    /** 失败项描述列表（PASS 时为空数组） */
    private List<String> failedItems;
}