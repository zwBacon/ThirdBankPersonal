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
 * 菜单（启动扫描生成）。
 */
@Data
@TableName("aurum_menu")
public class MenuEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String menuCode;
    private String menuName;
    private String menuType;
    private String appCode;
    private String parentCode;
    private String routeName;
    private String routePath;
    private String component;
    private String icon;
    private String permissionCode;
    private Integer sortNo;
    private Integer visible;
    private String source;
    private String status;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;

    /** 树形展示用，不落库 */
    @TableField(exist = false)
    private List<MenuEntity> children = new ArrayList<>();
}
