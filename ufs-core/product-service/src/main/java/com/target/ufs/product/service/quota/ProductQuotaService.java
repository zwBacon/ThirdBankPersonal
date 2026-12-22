package com.target.ufs.product.service.quota;

import com.target.ufs.product.dto.request.quota.QuotaAdjustRequest;
import com.target.ufs.product.dto.request.quota.QuotaAllocUpdateRequest;
import com.target.ufs.product.dto.request.quota.QuotaConfirmReq;
import com.target.ufs.product.dto.request.quota.QuotaOccupyReq;
import com.target.ufs.product.dto.request.quota.QuotaReleaseReq;
import com.target.ufs.product.dto.request.quota.QuotaSaveRequest;
import com.target.ufs.product.dto.request.quota.QuotaUpdateRequest;
import com.target.ufs.product.dto.response.quota.FreezeRecordVO;
import com.target.ufs.product.dto.response.quota.QuotaBalanceResp;
import com.target.ufs.product.dto.response.quota.QuotaVO;

import java.util.List;

/**
 * 额度管理 Service（v2.1.0 重构：冻结记录改造）。
 *
 * <p><b>v2.1.0 变更</b>：</p>
 * <ul>
 *   <li>{@code adjustQuota} —— 返回 {@link QuotaBalanceResp}（原返回 void）</li>
 *   <li>{@code occupyQuota} —— 参数 {@code QuotaOccupyReq}，返回 {@link QuotaBalanceResp}</li>
 *   <li>{@code releaseQuota} —— 参数 {@code QuotaReleaseReq}，返回 {@link QuotaBalanceResp}</li>
 *   <li>{@code confirmQuota} —— 参数 {@code QuotaConfirmReq}，返回 {@link QuotaBalanceResp}</li>
 *   <li>新增 {@link #listFreezeRecords(Long)} —— 查询该额度下未关闭冻结记录</li>
 * </ul>
 *
 * <p>旧 {@code QuotaActionRequest} 已 {@code @Deprecated}（不再被 Service 接收）。</p>
 */
public interface ProductQuotaService {

    QuotaVO getDetail(Long quotaId);

    List<QuotaVO> listByIssue(Long issueId);

    /** 文档 3.10.3 新建额度配置（issueId 下已有额度时报错） */
    Long saveQuota(QuotaSaveRequest request, Long operatorId);

    /** 文档 3.10.4 更新额度总额与预警阈值（以路径 id 为准） */
    void updateQuota(Long quotaId, QuotaUpdateRequest request, Long operatorId);

    /** v2.1.0：调整额度总额（正/负），requestNo 幂等 5min */
    QuotaBalanceResp adjustQuota(Long quotaId, QuotaAdjustRequest request, Long operatorId);

    /** v2.1.0：冻结额度（生成冻结记录），bizNo 幂等 */
    QuotaBalanceResp occupyQuota(Long quotaId, QuotaOccupyReq request, Long operatorId);

    /** v2.1.0：释放冻结额度（针对某条记录），bizNo + amount 幂等 5min */
    QuotaBalanceResp releaseQuota(Long quotaId, QuotaReleaseReq request, Long operatorId);

    /** v2.1.0：确认冻结占用（转已售，针对某条记录），bizNo + amount 幂等 5min */
    QuotaBalanceResp confirmQuota(Long quotaId, QuotaConfirmReq request, Long operatorId);

    /** 文档 3.10.5 批量更新额度分配（增量合并，保留 sold/frozen） */
    void updateAllocs(Long quotaId, QuotaAllocUpdateRequest request, Long operatorId);

    /** v2.1.0 新增：查询该额度下未关闭的冻结记录（status != 'CLOSED'） */
    List<FreezeRecordVO> listFreezeRecords(Long quotaId);
}
