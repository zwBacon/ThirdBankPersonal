package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("aurum_user")
public class UserEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String userCode;
    private String username;
    private String realName;
    private String passwordHash;
    private String appCode;
    private String status;
    private Integer isSuperAdmin;
    private Long mainOrgId;
    private Long mainDeptId;
    private Long mainPositionId;
    private Integer approvalEnabled;
    private String userType;
    private String employeeNo;
    private String mobile;
    private String email;
    private LocalDateTime effectiveStart;
    private LocalDateTime effectiveEnd;
    private Integer mfaFlag;
    private String exceptionScope;
    private LocalDateTime lastLoginTime;
    private String remark;
    private Integer isDeleted;
    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;
}
