package com.target.ufs.product.service.quota;

import com.target.ufs.product.entity.quota.AurumProductQuotaChangeLog;

import java.util.List;

/**
 * 额度变更日志 Service（v2.1.0 扩展）。
 *
 * <p><b>v2.1.0 变更</b>：{@link #log} 新增 {@code bizNo} / {@code requestNo} 两个可选参数，
 * 便于审计追踪到具体冻结记录（occupy / release / confirm 用 bizNo）或调整请求（adjust 用 requestNo）。</p>
 */
public interface ProductQuotaChangeLogService {

    /**
     * 记录一次额度变更（审计用）。
     *
     * @param issueId       发行批次 ID
     * @param quotaId       额度 ID
     * @param changeDesc    变更描述（如"冻结额度"/"释放冻结额度"/"冻结转已售"/"调整额度"）
     * @param oldTotal      变更前总额度
     * @param newTotal      变更后总额度
     * @param changeAmount  变更金额（正负均可）
     * @param bizNo         关联业务单号（occupy / release / confirm 时传入；adjust / save / update 传 null）
     * @param requestNo     关联请求幂等号（adjust 时传入；其余传 null）
     * @param operatorId    操作人
     */
    void log(String issueId,
             Long quotaId,
             String changeDesc,
             String oldTotal,
             String newTotal,
             String changeAmount,
             String bizNo,
             String requestNo,
             Long operatorId);

    List<AurumProductQuotaChangeLog> listByQuota(Long quotaId);

    List<AurumProductQuotaChangeLog> listByIssue(Long issueId);
}
