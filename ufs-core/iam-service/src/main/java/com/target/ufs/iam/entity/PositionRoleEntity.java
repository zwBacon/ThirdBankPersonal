package com.target.ufs.iam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("aurum_position_role")
public class PositionRoleEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long positionId;
    private Long roleId;
    private LocalDateTime createdTime;
}
