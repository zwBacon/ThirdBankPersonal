package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业务中心注册表。
 */
@Data
@TableName("aurum_app")
public class AppEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String appCode;
    private String appName;
    private String appType;
    private String icon;
    private String homeRoute;
    private Integer sortNo;
    private Integer visible;
    private String status;
    private String remark;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
