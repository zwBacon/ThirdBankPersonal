package com.target.ydbank.config.platform.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件业务关联，对应 plt_file_biz：按 biz_type + biz_id 归属，被引用文件不可删除。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_file_biz")
public class PltFileBiz extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 文件 ID */
    private Long fileId;

    /** 业务类型，如 APPROVAL / PRODUCT_ATTACHMENT */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;

    /** 引用标记：1-业务引用中 / 0-已解除 */
    private Integer refFlag;

    /** 备注 */
    private String remark;
}
