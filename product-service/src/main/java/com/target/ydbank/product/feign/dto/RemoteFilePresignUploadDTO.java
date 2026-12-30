package com.target.ydbank.product.feign.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 预签名上传请求（服务间内部契约，字段与配置中心文件契约一致）。
 */
@Data
public class RemoteFilePresignUploadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件名 */
    private String fileName;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;
}
