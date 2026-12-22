package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 权限资源（页面组件 / 按钮 / 后端 API，启动扫描生成）。
 */
@Data
@TableName("aurum_permission")
public class PermissionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String permissionCode;
    private String permissionName;
    private String permissionType;
    private String appCode;
    private String moduleCode;
    private String parentCode;
    private String resourcePath;
    private String routePath;
    private String componentPath;
    private String icon;
    private String httpMethod;
    private String apiPath;
    private String actionCode;
    private String source;
    private String status;
    private Integer sortNo;
    private String description;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;

    /** 树形展示用，不落库 */
    @TableField(exist = false)
    private List<PermissionEntity> children = new ArrayList<>();
}
