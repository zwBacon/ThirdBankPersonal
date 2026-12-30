package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品文件视图对象：审批单与产品附件统一展示，含版本与引用标记。
 */
@Data
public class ProductFileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件登记记录 ID */
    private Long id;

    /** 产品 ID */
    private Long productId;

    /** 文件业务编码 */
    private String fileCode;

    /** 文件名 */
    private String fileName;

    /** 文件类型：APPROVAL-审批单 / ATTACHMENT-产品附件 */
    private String fileType;

    /** 附件编码 */
    private String attachCode;

    /** 来源：GENERATED-生成 / UPLOADED-上传 */
    private String sourceType;

    /** 文件柜文件 ID */
    private Long fileId;

    /** 版本号 */
    private Integer versionNo;

    /** 是否被审批引用：1-已引用 / 0-未引用 */
    private Integer refFlag;

    /** 版本状态：ENABLED-当前版本 / HISTORY-历史版本 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
