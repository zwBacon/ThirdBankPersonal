package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文档模板视图对象：含占位符清单与未映射数量，供页面判定是否可启用。
 */
@Data
public class DocTemplateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模板 ID */
    private Long id;

    /** 模板编码 */
    private String templateCode;

    /** 模板名称 */
    private String templateName;

    /** 模板类型：GENERATABLE-可生成 / FIXED-固定文件 */
    private String templateType;

    /** 所属产品类型 ID */
    private Long prodTypeId;

    /** 模板文件 ID */
    private Long fileId;

    /** 取数脚本编码 */
    private String scriptCode;

    /** 取数脚本名称 */
    private String scriptName;

    /** 脚本参数配置，JSON 格式 */
    private String scriptParams;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 占位符清单 */
    private List<DocPlaceholderVO> placeholders;

    /** 未完成映射的占位符数量 */
    private Integer unmappedCount;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
