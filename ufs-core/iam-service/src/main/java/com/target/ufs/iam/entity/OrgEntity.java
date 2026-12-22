package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("aurum_org")
public class OrgEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orgCode;
    private String orgName;
    private String shortName;
    private String appCode;
    private String orgType;
    private Integer orgLevel;
    private Long parentId;
    private Long parentOrgId;
    private String orgPath;
    private Integer approvalEnabled;
    private String leaderName;
    private String contactPhone;
    private String address;
    private String status;
    private Integer sortNo;
    private String remark;
    private Integer isDeleted;
    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;
}
