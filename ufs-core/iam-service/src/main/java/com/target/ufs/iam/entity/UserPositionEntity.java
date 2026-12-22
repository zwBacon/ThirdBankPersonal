package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("aurum_user_position")
public class UserPositionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long positionId;
    private Integer isPrimary;
    private LocalDateTime createdTime;
}
