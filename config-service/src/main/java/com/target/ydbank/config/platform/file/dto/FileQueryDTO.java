package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件查询条件。
 */
@Data
public class FileQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件名，模糊匹配 */
    @Size(max = 256, message = "文件名长度不能超过 256")
    private String fileName;

    /** 文件编码 */
    @Size(max = 64, message = "文件编码长度不能超过 64")
    private String fileCode;

    /** 文件类型 */
    @Size(max = 32, message = "文件类型长度不能超过 32")
    private String fileType;

    /** 归类/分档 */
    @Size(max = 64, message = "归类长度不能超过 64")
    private String category;

    /** 业务类型 */
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 业务对象 ID */
    @Size(max = 64, message = "业务对象 ID 长度不能超过 64")
    private String bizId;

    /** 页码 */
    @Min(value = 1, message = "页码不能小于 1")
    private Long pageNum = 1L;

    /** 每页条数 */
    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Long pageSize = 20L;
}
