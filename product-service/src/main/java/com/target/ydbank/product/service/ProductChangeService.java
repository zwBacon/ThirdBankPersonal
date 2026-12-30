package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.product.dto.ChangeCompareVO;
import com.target.ydbank.product.dto.ChangeImpactVO;
import com.target.ydbank.product.dto.ChangeInitiateDTO;
import com.target.ydbank.product.dto.ChangeItemDTO;
import com.target.ydbank.product.dto.ChangeSubmitDTO;
import com.target.ydbank.product.dto.ChangeVersionDetailVO;
import com.target.ydbank.product.dto.ChangeVersionQueryDTO;
import com.target.ydbank.product.dto.ChangeVersionVO;
import com.target.ydbank.product.entity.PrdProduct;

import java.util.List;

/**
 * 产品变更服务。
 * <p>
 * 依据《产品中心》11.10：变更生成新版本并记录前后值与生效日期；变更必须走审批流程；
 * 已生效版本不可覆盖，只能再次变更；关键要素变更须校验存量业务影响并提示；
 * 紧急更正可由超级管理员发起强制变更通道，全程审计并告警。
 */
public interface ProductChangeService {

    /**
     * 发起变更：仅已上架或已下架产品可变更，版本号递增生成草稿版本。
     */
    Long initiate(Long productId, ChangeInitiateDTO dto, String idempotentKey);

    /**
     * 填写变更项：仅草稿版本可改，校验字段在产品快照范围内。
     */
    void saveItems(Long versionId, List<ChangeItemDTO> items, String idempotentKey);

    /**
     * 变更前后值比对。
     */
    ChangeCompareVO compare(Long versionId);

    /**
     * 存量业务影响评估：关键要素变更须确认后方可提交。
     */
    ChangeImpactVO impact(Long versionId);

    /**
     * 提交变更审批；强制变更版本由超级管理员直接生效并告警。
     */
    void submit(Long versionId, ChangeSubmitDTO dto, String idempotentKey);

    /**
     * 变更历史分页查询。
     */
    Page<ChangeVersionVO> page(ChangeVersionQueryDTO query);

    /**
     * 变更版本详情：含变更项比对与关键要素清单。
     */
    ChangeVersionDetailVO detail(Long versionId);

    /**
     * 按审批实例状态同步变更结果：通过即应用变更并生效，拒绝即回退版本与产品状态。
     */
    ApprovalInstanceDTO syncApproval(PrdProduct product);
}
