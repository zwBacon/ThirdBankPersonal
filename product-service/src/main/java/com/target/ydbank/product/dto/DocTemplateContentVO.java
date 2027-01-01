package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文档模板预览/下载结果：返回渲染后的正文与未能取数的占位符。
 */
@Data
public class DocTemplateContentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模板 ID */
    private Long templateId;

    /** 模板编码 */
    private String templateCode;

    /** 文件名，前端按此下载 */
    private String fileName;

    /** 渲染后的正文 */
    private String content;

    /** 未能取数的占位符编码 */
    private List<String> unresolvedPlaceholders;
}
