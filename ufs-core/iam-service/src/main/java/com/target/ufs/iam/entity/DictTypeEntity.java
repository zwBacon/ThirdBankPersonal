package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字典类型（配置中心统一管理，值分库存储）。
 */
@Data
@TableName("aurum_dict_type")
public class DictTypeEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String dictTypeCode;
    private String dictTypeName;
    private String appCode;
    private String storageType;
    private String status;
    private String remark;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
