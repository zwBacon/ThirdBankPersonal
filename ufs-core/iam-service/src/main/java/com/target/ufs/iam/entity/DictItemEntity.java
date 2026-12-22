package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字典项（仅 LOCAL 类型保存在配置中心库）。
 */
@Data
@TableName("aurum_dict_item")
public class DictItemEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String dictTypeCode;
    private String itemCode;
    private String itemLabel;
    private String itemValue;
    private Integer sortNo;
    private String status;
    private String remark;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
