package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板上传请求：模板文件经预签名地址直传对象存储，产品侧登记元信息并扫描正文占位符（R-031）。
 */
@Data
public class DocTemplateUploadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模板编码，全局唯一 */
    @NotBlank(message = "模板编码不能为空")
    @Size(max = 64, message = "模板编码长度不能超过 64")
    private String templateCode;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 128, message = "模板名称长度不能超过 128")
    private String templateName;

    /** 模板类型：GENERATABLE-可生成 / FIXED-固定文件 */
    @NotBlank(message = "模板类型不能为空")
    @Pattern(regexp = "GENERATABLE|FIXED", message = "模板类型只能为 GENERATABLE 或 FIXED")
    private String templateType;

    /** 所属产品类型 ID，可空表示通用 */
    private Long prodTypeId;

    /** 文件名 */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 256, message = "文件名长度不能超过 256")
    private String fileName;

    /** 存储桶 */
    @NotBlank(message = "存储桶不能为空")
    private String storageBucket;

    /** 对象路径 */
    @NotBlank(message = "对象路径不能为空")
    private String storagePath;

    /** 文件大小（字节） */
    @NotNull(message = "文件大小不能为空")
    private Long sizeBytes;

    /** MIME 类型 */
    @Size(max = 128, message = "MIME 类型长度不能超过 128")
    private String mimeType;

    /** 模板正文，用于扫描 ${} 占位符；固定文件可不传 */
    private String content;

    /** 取数脚本编码，仅可选择已注册脚本 */
    @Size(max = 128, message = "取数脚本编码长度不能超过 128")
    private String scriptCode;

    /** 脚本参数配置，JSON 格式 */
    @Size(max = 1000, message = "脚本参数长度不能超过 1000")
    private String scriptParams;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
