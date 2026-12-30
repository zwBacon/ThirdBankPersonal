package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品文件登记簿，对应 prd_product_file：审批单与产品附件统一登记，
 * 支撑《产品中心》11.7 的查询、版本管理与引用保护（R-032）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_file")
public class PrdProductFile extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 文件业务编码，同名文件共用编码并递增版本 */
    private String fileCode;

    /** 文件名 */
    private String fileName;

    /** 文件类型：APPROVAL-审批单 / ATTACHMENT-产品附件 */
    private String fileType;

    /** 附件编码，附件类文件使用 */
    private String attachCode;

    /** 来源：GENERATED-生成 / UPLOADED-上传 */
    private String sourceType;

    /** 文件柜文件 ID */
    private Long fileId;

    /** 文件版本号，同一文件编码从 1 递增 */
    private Integer versionNo;

    /** 是否被审批引用：1-已引用（不可删除）/ 0-未引用 */
    private Integer refFlag;

    /** 版本状态：ENABLED-当前版本 / HISTORY-历史版本 */
    private String status;

    /** 备注 */
    private String remark;
}
