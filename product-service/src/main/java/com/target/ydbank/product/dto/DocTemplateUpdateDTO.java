package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板修改请求：模板编码与模板类型创建后不可修改。
 * <p>
 * 传入新的模板文件（fileName 与 storagePath 等）即登记新版本文件并重新识别占位符；
 * 取数逻辑与占位符映射分别经取数逻辑配置与映射接口维护。
 */
@Data
public class DocTemplateUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 128, message = "模板名称长度不能超过 128")
    private String templateName;

    /** 所属产品类型 ID，可空表示通用 */
    private Long prodTypeId;

    /** 模板文件：替换模板时传入 */
    @Size(max = 256, message = "文件名长度不能超过 256")
    private String fileName;

    /** 存储桶：替换模板时传入 */
    @Size(max = 128, message = "存储桶长度不能超过 128")
    private String storageBucket;

    /** 对象路径：替换模板时传入 */
    @Size(max = 512, message = "对象路径长度不能超过 512")
    private String storagePath;

    /** 文件大小（字节）：替换模板时传入 */
    private Long sizeBytes;

    /** MIME 类型：替换模板时传入 */
    @Size(max = 128, message = "MIME 类型长度不能超过 128")
    private String mimeType;

    /** 模板正文：替换模板时由系统从模板文件解析，用于重新识别占位符 */
    private String content;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
