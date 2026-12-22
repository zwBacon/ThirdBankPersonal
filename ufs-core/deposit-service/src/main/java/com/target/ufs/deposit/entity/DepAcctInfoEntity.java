package com.target.ufs.deposit.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.target.ufs.deposit.common.DepositConstants;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName(DepositConstants.TABLE_DEP_ACCT_INFO)
public class DepAcctInfoEntity {

    // ⭐ 雪花算法生成账户ID
    @TableId(type = IdType.ASSIGN_ID)
    private Long acctId;

    private Long prodId;
    private String currency;
    private BigDecimal balance;
    private BigDecimal availBalance;
    private BigDecimal freezeAmount;
    private Integer acctStatus;
    private BigDecimal execRate;
    private String openOrgId;
    private LocalDateTime openTime;
    private LocalDate valueDate;
    private LocalDate matureDate;
    private Integer acctClass;
    private Integer transferFlag;
    private LocalDate lastIntDate;
    private LocalDate nextIntDate;
    private BigDecimal accruedInt;
    private Integer pwdFlag;

    // ⭐ 乐观锁版本号
    @Version
    private Integer version;

    // ⭐ 逻辑删除
    @TableLogic(value = DepositConstants.LOGIC_NOT_DELETED_STR, delval = DepositConstants.LOGIC_DELETED_STR)
    @TableField(DepositConstants.COLUMN_IS_DELETED)
    private Integer isDeleted;

    // 自动填充
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}