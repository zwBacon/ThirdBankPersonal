package com.target.ufs.deposit.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.target.ufs.deposit.common.DepositConstants;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName(DepositConstants.TABLE_DEP_ACCT_EVENT)
public class DepAcctEventEntity {

    // ⭐ 雪花算法生成事件ID
    @TableId(type = IdType.ASSIGN_ID)
    private Long eventId;

    private Long acctId;
    private Integer eventType;        // smallint
    private String dcFlag;            // char(1): 'D' 或 'C'
    private BigDecimal txnAmt;
    private BigDecimal balBefore;
    private BigDecimal balAfter;
    private LocalDateTime eventTime;
    private String channelSn;
    private LocalDate acctDate;
    private Integer procStatus;       // 处理状态
    private Integer reverseFlag;      // 冲正标志 0-正常 1-已冲正
    private Long origEventId;         // 原事件ID（冲正时关联）
    private String oppAcctNo;
    private String oppAcctName;
    private String oppBankCode;
    private String txnSummary;
    private BigDecimal feeAmt;
    private String globalSn;          // 全局流水号（分布式链路追踪）

    // ⭐ 逻辑删除（流水表通常不允许物理删除，保留此字段做软标记）
    @TableLogic(value = DepositConstants.LOGIC_NOT_DELETED_STR, delval = DepositConstants.LOGIC_DELETED_STR)
    @TableField(DepositConstants.COLUMN_IS_DELETED)
    private Integer isDeleted;

    // ⭐ 仅插入时自动填充（无 update_time）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}