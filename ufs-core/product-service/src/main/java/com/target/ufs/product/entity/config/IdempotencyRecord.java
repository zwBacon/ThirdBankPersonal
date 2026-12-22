package com.target.ufs.product.entity.config;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 幂等记录（aurum_idempotency_record）。
 *
 * <p>唯一索引 {@code uk_aurum_idempotency_key}；无 operator_id / expire_at，操作人落审计，
 * 过期由 created_at + status 归档。</p>
 */
@Data
@TableName("aurum_idempotency_record")
public class IdempotencyRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 作用域键：{productId}:{action}:{clientKey} */
    private String idempotencyKey;
    private String productId;
    private String action;
    /** 请求体规范化后的 SHA-256 */
    private String requestHash;
    /** 首次成功响应 JSON（回放用） */
    private String responseJson;
    /** IN_PROGRESS / SUCCESS / FAILED / ARCHIVED */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
