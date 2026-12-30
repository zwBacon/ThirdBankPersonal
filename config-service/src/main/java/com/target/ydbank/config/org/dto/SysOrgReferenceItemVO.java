package com.target.ydbank.config.org.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 机构引用条目：部门、用户或产品对机构的引用。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SysOrgReferenceItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 引用对象 ID */
    private Long refId;

    /** 引用对象编码（部门编码 / 用户名 / 产品代码） */
    private String refCode;

    /** 引用对象名称 */
    private String refName;

    /** 引用对象状态 */
    private String status;
}
