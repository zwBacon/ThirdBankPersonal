package com.target.ufs.common.core.result;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.target.ufs.common.core.constant.CommonConstants;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页响应（扁平结构，对齐 FRONTEND_SPEC v1.2.3 4.2）。
 *
 * <p><b>字段</b>：{@code code / success / pageNum / pageSize / total / pages / records}。
 * 前端固定读 {@code records}；分页响应<b>不加 traceId</b>（与前端类型定义严格一致）。</p>
 *
 * <p>由产品中心 {@code PageResponseAdvice} 在 Controller 返回 {@code Result<Page<T>>} 时自动包装；
 * 其他服务可选择继承该 Advice 或手动调用 {@link #of(Page)}。</p>
 *
 * @param <T> 行数据类型
 * @author ufs-core
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private String code;
    private Boolean success;
    private String pageNum;
    private String pageSize;
    private String total;
    private String pages;
    private List<T> records;

    /**
     * 由 MyBatis-Plus {@link Page} 转换为前端扁平分页结构。
     *
     * @param page MP 分页对象（current / size / total / pages / records）
     * @param <T>  行数据类型
     * @return 扁平分页响应（{@code code="200" success=true}）
     */
    public static <T> PageResult<T> of(Page<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setCode(CommonConstants.SUCCESS_CODE);
        r.setSuccess(Boolean.TRUE);              // 强制 set，禁止 null
        r.setPageNum(String.valueOf(page.getCurrent()));
        r.setPageSize(String.valueOf(page.getSize()));
        r.setTotal(String.valueOf(page.getTotal()));
        r.setPages(String.valueOf(page.getPages()));
        r.setRecords(page.getRecords());
        return r;
    }
}
