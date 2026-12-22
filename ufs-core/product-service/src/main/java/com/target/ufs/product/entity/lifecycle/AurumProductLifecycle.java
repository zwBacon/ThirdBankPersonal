package com.target.ufs.product.entity.lifecycle;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_lifecycle")
public class AurumProductLifecycle {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String nodeStatus;
    private String nodeLabel;
    private String actionName;
    private String operatorId;
    private String operatorName;
    private String reachedAt;
    private String durationDesc;
    private String remark;
    private String reachedFlag;
    private String sortOrder;

    /* ==================== v2.2 事件化（契约 §2.13；旧 node_* 列保留给旧读接口） ==================== */
    /** 事件码（LifecycleEventTypeEnum） */
    private String eventType;
    private String fromStage;
    private String toStage;
    private String fromApprovalStatus;
    private String toApprovalStatus;
    private String fromListingStatus;
    private String toListingStatus;
    private String fromSalesStatus;
    private String toSalesStatus;
    /** 事件发生时间（与 reached_at 并存，新读接口优先 event_time） */
    private String eventTime;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}