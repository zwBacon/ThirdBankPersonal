package com.target.ufs.product.dto.response.change;

import lombok.Data;

/**
 * 提交审批统一响应（v2.1 文档 3.23.6 / 3.26.5）
 * 序列化为 {code,success,data:{instanceId:"1",instanceCode:"INST-0001"}}
 */
@Data
public class SubmitResultVO {

    private String instanceId;
    private String instanceCode;

    public static SubmitResultVO of(Long instanceId, String instanceCode) {
        SubmitResultVO vo = new SubmitResultVO();
        vo.setInstanceId(instanceId == null ? null : String.valueOf(instanceId));
        vo.setInstanceCode(instanceCode);
        return vo;
    }
}