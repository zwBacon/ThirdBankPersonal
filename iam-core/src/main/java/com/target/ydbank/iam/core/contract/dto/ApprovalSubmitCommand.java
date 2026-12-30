package com.target.ydbank.iam.core.contract.dto;

import java.io.Serializable;

/**
 * 审批提交命令：业务模块保存数据后调用配置中心审批引擎，服务间内部契约。
 */
public class ApprovalSubmitCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码 */
    private String moduleCode;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;

    /** 业务标题，用于替换模板前缀中的 ${bizTitle} */
    private String bizTitle;

    /** 紧急程度：NORMAL / IMPORTANT / URGENT */
    private String urgency;

    /** 提交人 userId */
    private Long submitUserId;

    /** 提交人姓名 */
    private String submitUserName;

    /** 备注 */
    private String remark;

    public String getModuleCode() {
        return moduleCode;
    }

    public void setModuleCode(String moduleCode) {
        this.moduleCode = moduleCode;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public String getBizId() {
        return bizId;
    }

    public void setBizId(String bizId) {
        this.bizId = bizId;
    }

    public String getBizNo() {
        return bizNo;
    }

    public void setBizNo(String bizNo) {
        this.bizNo = bizNo;
    }

    public String getBizTitle() {
        return bizTitle;
    }

    public void setBizTitle(String bizTitle) {
        this.bizTitle = bizTitle;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public Long getSubmitUserId() {
        return submitUserId;
    }

    public void setSubmitUserId(Long submitUserId) {
        this.submitUserId = submitUserId;
    }

    public String getSubmitUserName() {
        return submitUserName;
    }

    public void setSubmitUserName(String submitUserName) {
        this.submitUserName = submitUserName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
