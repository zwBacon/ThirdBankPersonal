package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 内置取数脚本视图对象：供模板配置选择脚本并绑定参数（《产品中心》11.6）。
 */
@Data
public class DocScriptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 脚本编码 */
    private String scriptCode;

    /** 脚本名称 */
    private String scriptName;

    /** 脚本说明 */
    private String description;

    /** 允许传入的参数编码 */
    private List<String> paramCodes;

    /** 输出字段清单；动态取数脚本返回空清单 */
    private List<String> outputFields;
}
