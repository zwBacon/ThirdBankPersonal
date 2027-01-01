package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板上传请求：模板文件经预签名地址直传对象存储，产品侧登记元信息并识别正文占位符（R-031）。
 * <p>
 * 取数逻辑与必需入参在上传后单独配置（见 {@link DocTemplateLogicDTO}），上传阶段只关注模板文件本身。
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

    /** 所属产品类型 ID，可空表示通用；动态取数脚本按此解析结果字段 */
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

    /** 模板正文：上传时由系统从模板文件解析，用于自动识别 ${} 占位符 */
    private String content;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
