package com.target.ufs.common.core.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页入参基类（B1 新建，原产品中心各 {@code XxxPageRequest} 上提）。
 *
 * <p>约定：{@code pageNum} 默认 {@code 1}；{@code pageSize} 默认 {@code 10}。
 * 业务子类 {@code extends PageReq} 后仅需声明业务筛选字段。</p>
 *
 * <p><b>校验说明</b>：本类<b>不</b>加 {@code @Min/@Max}（原产品中心 {@code ProductPageRequest} 无校验）；
 * 子类如带校验注解，由子类自行持有；后续如需统一上提校验，由业务方发起提案。</p>
 *
 * @author ufs-core
 */
@Data
public class PageReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页码，默认 {@code 1}。 */
    private Integer pageNum = 1;

    /** 每页条数，默认 {@code 10}。 */
    private Integer pageSize = 10;
}
