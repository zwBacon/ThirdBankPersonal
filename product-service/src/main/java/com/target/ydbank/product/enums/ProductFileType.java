package com.target.ydbank.product.enums;

/**
 * 产品文件类型，对应 prd_product_file.file_type（《产品中心》11.7）。
 */
public enum ProductFileType {

    /** 审批单：申报审批单、发行审批单 */
    APPROVAL,

    /** 产品附件：生成或上传 */
    ATTACHMENT
}
