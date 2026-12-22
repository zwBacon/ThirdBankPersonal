package com.target.ufs.customer.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.target.ufs.customer.common.CustomerConstants;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(CustomerConstants.TABLE_CUST_BASE_INFO)
public class CustBaseInfoEntity {

    // ⭐ 雪花算法生成客户ID
    @TableId(type = IdType.ASSIGN_ID)
    private Long custId;

    private Integer custType;          // smallint
    private Integer idType;            // 证件类型
    private String idNo;               // 证件号码（需加密/脱敏）
    private String custName;
    private String countryCode;
    private String regionCode;
    private String mobile;
    private String email;
    private String address;
    private Integer status;            // 1-正常 0-冻结等
    private Integer riskLevel;         // 风险等级
    private Integer taxResidentStatus; // CRS税收居民身份
    private String occupationCode;
    private String custSource;
    private String manageOrgId;
    private String manageEmpId;

    private LocalDateTime openTime;    // 开户时间

    private Integer kycFlag;           // KYC 标识
    private Integer kycResult;
    private LocalDateTime kycPassTime;
    private Integer ecifSyncFlag;      // ECIF同步标志

    // ⭐ 乐观锁版本号
    @Version
    private Integer version;

    // ⭐ 逻辑删除（0-未删，1-已删）
    @TableLogic(value = CustomerConstants.LOGIC_NOT_DELETED_STR, delval = CustomerConstants.LOGIC_DELETED_STR)
    @TableField(CustomerConstants.COLUMN_IS_DELETED)
    private Integer isDeleted;

    // 审计字段（创建人/更新人 为 String 类型）
    private String createBy;
    private String updateBy;

    // 自动填充（由 MyMetaObjectHandler 处理）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}