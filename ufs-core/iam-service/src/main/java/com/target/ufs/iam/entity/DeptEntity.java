package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("aurum_dept")
public class DeptEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String deptCode;
    private String deptName;
    private String appCode;
    private Long orgId;
    private Long parentId;
    private String deptType;
    private Long leaderUserId;
    private String leaderName;
    private Integer approvalEnabled;
    private String status;
    private Integer sortNo;
    private String remark;
    private Integer isDeleted;
    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;
}
