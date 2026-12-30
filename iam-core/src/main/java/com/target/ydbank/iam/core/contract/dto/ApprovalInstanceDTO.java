package com.target.ydbank.iam.core.contract.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批实例摘要：服务间内部契约返回体。
 */
public class ApprovalInstanceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审批实例 ID */
    private Long id;

    /** 审批实例编号 */
    private String instanceNo;

    /** 所属模块编码 */
    private String moduleCode;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;

    /** 任务标题 */
    private String title;

    /** 紧急程度 */
    private String urgency;

    /** 实例状态 */
    private String status;

    /** 当前节点名称 */
    private String currentNodeName;

    /** 提交人 userId */
    private Long submitUserId;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 最晚结束时间 */
    private LocalDateTime deadline;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInstanceNo() {
        return instanceNo;
    }

    public void setInstanceNo(String instanceNo) {
        this.instanceNo = instanceNo;
    }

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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrentNodeName() {
        return currentNodeName;
    }

    public void setCurrentNodeName(String currentNodeName) {
        this.currentNodeName = currentNodeName;
    }

    public Long getSubmitUserId() {
        return submitUserId;
    }

    public void setSubmitUserId(Long submitUserId) {
        this.submitUserId = submitUserId;
    }

    public LocalDateTime getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(LocalDateTime submitTime) {
        this.submitTime = submitTime;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }
}
