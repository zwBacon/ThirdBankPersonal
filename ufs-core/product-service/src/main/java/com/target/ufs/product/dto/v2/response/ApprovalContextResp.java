package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/approvals/instances/{id}/context 响应（契约 §2.10）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApprovalContextResp {

    private Instance instance;
    private List<Task> tasks;
    private Object productState;
    private ParamVersion paramVersion;
    private List<AttachmentItem> attachmentItems;
    private Object quota;
    private List<IssueItem> issues;
    private List<Opinion> opinionChain;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Instance {
        private String instanceId;
        private String instanceCode;
        private String approvalType;
        private String status;
        private Node currentNode;
        private Submitter submitter;
        private String submittedAt;
    }

    @Data
    public static class Node {
        private String code;
        private String name;
    }

    @Data
    public static class Submitter {
        private String id;
        private String name;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Task {
        private String taskId;
        private String nodeName;
        private String assignee;
        private String status;
        private List<Action> allowedActions;
    }

    @Data
    public static class Action {
        private String code;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ParamVersion {
        private Integer no;
        private String status;
        private List<Diff> diff;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Diff {
        private String fieldCode;
        private String before;
        private String after;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AttachmentItem {
        private String itemCode;
        private String itemName;
        private String verifyStatus;
        private String genStatus;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IssueItem {
        private String issueId;
        private String status;
        private String saleMode;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Opinion {
        private String node;
        private String approver;
        private String result;
        private String comment;
        private String at;
    }
}
