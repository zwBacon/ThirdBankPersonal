package com.target.ydbank.product.feign.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 预签名上传结果（服务间内部契约）：调用方凭 URL 直传对象存储后回传路径登记元信息。
 */
@Data
public class RemoteFilePresignVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 存储桶 */
    private String bucket;

    /** 对象路径 */
    private String objectName;

    /** 预签名地址 */
    private String url;

    /** 有效期（秒） */
    private Integer expireSeconds;
}
