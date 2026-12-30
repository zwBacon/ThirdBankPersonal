package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品附件视图：附件类型与当前可用文件，来源为生成或上传。
 */
@Data
public class IssueAttachmentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件类型 ID */
    private Long attachTypeId;

    /** 附件编码 */
    private String attachCode;

    /** 附件名称 */
    private String attachName;

    /** 是否必需：1-必需 / 0-可选 */
    private Integer requiredFlag;

    /** 是否可生成：1-可生成 / 0-仅可上传 */
    private Integer generableFlag;

    /** 当前可用文件 ID */
    private Long fileId;

    /** 附件来源：GENERATED-生成 / UPLOADED-上传 */
    private String sourceType;

    /** 最近更新（生成或上传）时间 */
    private LocalDateTime updateTime;
}
