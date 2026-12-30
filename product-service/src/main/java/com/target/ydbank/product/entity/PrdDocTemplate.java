package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档模板，对应 prd_doc_template：扫描占位符并绑定取数脚本，占位符未完成映射不可启用（《产品中心》11.6）。
 * <p>
 * 模板变更不影响已生成文件：生成时读取模板正文即时渲染，已生成文件保留其文件柜版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_doc_template")
public class PrdDocTemplate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 模板编码，全局唯一 */
    private String templateCode;

    /** 模板名称 */
    private String templateName;

    /** 模板类型：GENERATABLE-可生成 / FIXED-固定文件 */
    private String templateType;

    /** 所属产品类型 ID，可空表示通用 */
    private Long prodTypeId;

    /** 模板文件 ID，指向文件柜 */
    private Long fileId;

    /** 取数脚本编码，仅可选择已注册脚本 */
    private String scriptCode;

    /** 脚本参数配置，JSON 格式 */
    private String scriptParams;

    /** 模板正文：占位符扫描与渲染源 */
    private String content;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
