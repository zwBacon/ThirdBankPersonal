package com.target.ufs.product.dto.request.issue;

import com.target.ufs.common.core.result.PageReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品发行批次分页请求（S3：pageNum/pageSize 上提至 {@link PageReq}）。
 *
 * <p>pageNum 默认 1、pageSize 默认 10 由 {@link PageReq} 提供；本类仅声明业务筛选字段。</p>
 *
 * @author ufs-core
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductIssuePageRequest extends PageReq {
    private Long productId;
    private String issueStatus;
    private String issueName;
}
