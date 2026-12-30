package com.target.ydbank.config.platform.file.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 预签名结果：调用方凭 URL 直传或直取对象存储，不经过服务内存。
 */
@Data
public class FilePresignVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 存储桶 */
    private String bucket;

    /** 对象路径，上传完成后回传用于登记元信息 */
    private String objectName;

    /** 预签名地址 */
    private String url;

    /** 有效期（秒） */
    private Integer expireSeconds;
}
