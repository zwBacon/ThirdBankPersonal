package com.target.ufs.product.service.impl.quota;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.entity.quota.AurumProductQuotaChangeLog;
import com.target.ufs.product.mapper.quota.AurumProductQuotaChangeLogMapper;
import com.target.ufs.product.service.quota.ProductQuotaChangeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 额度变更日志 Service 实现（v2.1.0 扩展）。
 */
@Service
@RequiredArgsConstructor
public class ProductQuotaChangeLogServiceImpl implements ProductQuotaChangeLogService {

    private final AurumProductQuotaChangeLogMapper quotaChangeLogMapper;

    @Override
    public void log(String issueId, Long quotaId, String changeDesc,
                    String oldTotal, String newTotal, String changeAmount,
                    String bizNo, String requestNo, Long operatorId) {
        AurumProductQuotaChangeLog logEntity = new AurumProductQuotaChangeLog();
        logEntity.setIssueId(issueId);
        logEntity.setQuotaId(String.valueOf(quotaId));
        logEntity.setChangeDesc(changeDesc);
        logEntity.setOldTotal(oldTotal);
        logEntity.setNewTotal(newTotal);
        logEntity.setChangeAmount(changeAmount);
        logEntity.setBizNo(bizNo);
        logEntity.setRequestNo(requestNo);
        logEntity.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        logEntity.setCreatedBy(String.valueOf(operatorId));
        logEntity.setCreatedAt(ProductDateRangeUtils.nowStr());
        logEntity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        logEntity.setVersion(ProductConstants.INITIAL_VERSION);

        quotaChangeLogMapper.insert(logEntity);
    }

    @Override
    public List<AurumProductQuotaChangeLog> listByQuota(Long quotaId) {
        return quotaChangeLogMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuotaChangeLog>()
                        .eq(AurumProductQuotaChangeLog::getQuotaId, String.valueOf(quotaId))
                        .orderByDesc(AurumProductQuotaChangeLog::getCreatedAt));
    }

    @Override
    public List<AurumProductQuotaChangeLog> listByIssue(Long issueId) {
        return quotaChangeLogMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuotaChangeLog>()
                        .eq(AurumProductQuotaChangeLog::getIssueId, String.valueOf(issueId))
                        .orderByDesc(AurumProductQuotaChangeLog::getCreatedAt));
    }
}
