package com.target.ufs.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.target.ufs.customer.common.CustomerConstants;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = CustomerConstants.TABLE_CUST_ACCT_REL, autoResultMap = true) // autoResultMap = true 必须开启，否则 JacksonTypeHandler 不生效
public class CustAcctRelEntity {

    // ⭐ 雪花算法生成 ID（bigint 不自增，由应用层生成）
    @TableId(type = IdType.ASSIGN_ID)
    private Long relId;

    private Long custId;
    private Long acctId;

    // smallint -> Integer
    private Integer acctRole;

    @TableField(CustomerConstants.COLUMN_IS_PRIMARY)
    private Boolean isPrimary;

    private LocalDateTime bindTime;
    private Integer relStatus;     // 1有效 0无效 等
    private LocalDateTime unbindTime;

    // ⭐ JSONB 映射（使用 JacksonTypeHandler，存储为 Map 或 POJO）
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> authPerms;

    private BigDecimal dailyLimit;

    // ⭐ 乐观锁版本号
    @Version
    private Integer version;

    // ⭐ 逻辑删除（0=未删除，1=已删除）
    @TableLogic(value = CustomerConstants.LOGIC_NOT_DELETED_STR, delval = CustomerConstants.LOGIC_DELETED_STR)
    @TableField(CustomerConstants.COLUMN_IS_DELETED)
    private Integer isDeleted;

    // 自动填充（由 MetaObjectHandler 处理）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}