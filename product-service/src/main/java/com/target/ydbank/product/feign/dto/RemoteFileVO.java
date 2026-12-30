package com.target.ydbank.product.feign.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 文件视图（服务间内部契约）：产品侧仅需文件 ID 与版本信息。
 */
@Data
public class RemoteFileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件 ID */
    private Long id;

    /** 文件名 */
    private String fileName;

    /** 当前版本号 */
    private Integer currentVersion;
}
