package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@TableName("aurum_position")
public class PositionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String positionCode;
    private String positionName;
    private Long deptId;
    private String positionLevel;
    private Integer approvalEnabled;
    private String status;
    private Integer sortNo;
    private String description;
    private Integer isDeleted;
    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;

    @TableField(exist = false)
    private List<Long> roleIds = new ArrayList<>();
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private Long orgId;
    @TableField(exist = false)
    private String orgName;
    @TableField(exist = false)
    private Integer userCount;
}
