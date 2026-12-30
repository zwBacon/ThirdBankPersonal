package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品附件类型修改请求。
 * <p>
 * 附件编码已被生成明细 {@code prd_gen_detail.attach_code} 快照引用，创建后不可修改，
 * 请求中的 {@code attachCode} 仅用于回显；启停走独立接口。
 */
@Data
public class AttachTypeUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件编码，仅回显，服务端忽略 */
    private String attachCode;

    /** 附件名称 */
    @NotBlank(message = "附件名称不能为空")
    @Size(max = 128, message = "附件名称长度不能超过 128")
    private String attachName;

    /** 是否必需：1-必需 / 0-可选 */
    @Min(value = 0, message = "是否必需只能为 0 或 1")
    @Max(value = 1, message = "是否必需只能为 0 或 1")
    private Integer requiredFlag;

    /** 是否可生成：1-可生成 / 0-仅可上传 */
    @Min(value = 0, message = "是否可生成只能为 0 或 1")
    @Max(value = 1, message = "是否可生成只能为 0 或 1")
    private Integer generableFlag;

    /** 绑定的文档模板 ID，可生成附件使用 */
    private Long docTemplateId;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
