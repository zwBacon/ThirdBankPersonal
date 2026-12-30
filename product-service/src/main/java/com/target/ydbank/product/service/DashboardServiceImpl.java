package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.DashboardVO;
import com.target.ydbank.product.dto.NameCountVO;
import com.target.ydbank.product.dto.OperationLogVO;
import com.target.ydbank.product.entity.PrdAuditLog;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.mapper.PrdAuditLogMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 产品看板实现：统计口径按说明书 11.11，数据范围与台账一致（非超级管理员仅本人产品）。
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    /** 即将到期天数窗口 */
    private static final int EXPIRING_DAYS = 30;

    /** 最近操作动态条数 */
    private static final int RECENT_OPERATION_LIMIT = 10;

    /** 待审批状态集合：申报待审、发行待审、待审批与变更审批中 */
    private static final List<String> PENDING_APPROVAL_STATUSES = List.of(
            ProductStatus.DECLARE_PENDING.name(), ProductStatus.ISSUE_PENDING.name(),
            ProductStatus.PENDING_APPROVAL.name(), ProductStatus.CHANGING.name());

    private final PrdProductMapper prdProductMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final PrdAuditLogMapper prdAuditLogMapper;

    public DashboardServiceImpl(PrdProductMapper prdProductMapper, PrdTypeMapper prdTypeMapper,
                                PrdAuditLogMapper prdAuditLogMapper) {
        this.prdProductMapper = prdProductMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.prdAuditLogMapper = prdAuditLogMapper;
    }

    @Override
    public DashboardVO overview() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        Long ownerUserId = UserContextHolder.isSuperAdmin() ? null : userId;
        DashboardVO vo = new DashboardVO();
        vo.setTotalCount(count(scope(ownerUserId)));
        vo.setStatusDistribution(nullSafe(prdProductMapper.countGroupByStatus(ownerUserId)));
        vo.setTypeDistribution(resolveTypeNames(nullSafe(prdProductMapper.countGroupByTypeCode(ownerUserId))));
        vo.setNewCount(countNew(ownerUserId));
        vo.setPendingApprovalCount(countPendingApproval(ownerUserId));
        vo.setExpiringCount(countExpiring(ownerUserId));
        vo.setRecentOperations(recentOperations(ownerUserId));
        vo.setStatTime(LocalDateTime.now());
        return vo;
    }

    private LambdaQueryWrapper<PrdProduct> scope(Long ownerUserId) {
        LambdaQueryWrapper<PrdProduct> wrapper = Wrappers.lambdaQuery();
        if (ownerUserId != null) {
            wrapper.eq(PrdProduct::getOwnerUserId, ownerUserId);
        }
        return wrapper;
    }

    private Long count(LambdaQueryWrapper<PrdProduct> wrapper) {
        Long total = prdProductMapper.selectCount(wrapper);
        return total == null ? 0L : total;
    }

    /**
     * 本期新增：本自然月创建的产品数。
     */
    private Long countNew(Long ownerUserId) {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LambdaQueryWrapper<PrdProduct> wrapper = scope(ownerUserId)
                .ge(PrdProduct::getCreateTime, monthStart);
        return count(wrapper);
    }

    /**
     * 待审批数量：申报待审、发行待审、待审批与变更审批中产品之和。
     */
    private Long countPendingApproval(Long ownerUserId) {
        LambdaQueryWrapper<PrdProduct> wrapper = scope(ownerUserId)
                .in(PrdProduct::getProdStatus, PENDING_APPROVAL_STATUSES);
        return count(wrapper);
    }

    /**
     * 即将到期数量：30 天内到期且未到期产品。
     */
    private Long countExpiring(Long ownerUserId) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<PrdProduct> wrapper = scope(ownerUserId)
                .isNotNull(PrdProduct::getMaturityDate)
                .ge(PrdProduct::getMaturityDate, today)
                .le(PrdProduct::getMaturityDate, today.plusDays(EXPIRING_DAYS))
                .ne(PrdProduct::getProdStatus, ProductStatus.EXPIRED.name());
        return count(wrapper);
    }

    private List<NameCountVO> resolveTypeNames(List<NameCountVO> distribution) {
        Map<String, String> typeNames = new LinkedHashMap<>();
        for (PrdType type : prdTypeMapper.selectList(null)) {
            typeNames.put(type.getProdTypeCode(), type.getProdTypeName());
        }
        for (NameCountVO item : distribution) {
            item.setName(typeNames.getOrDefault(item.getName(), item.getName()));
        }
        return distribution;
    }

    private List<OperationLogVO> recentOperations(Long ownerUserId) {
        List<OperationLogVO> result = new ArrayList<>();
        for (PrdAuditLog auditLog : prdAuditLogMapper.selectRecent(ProductConstants.MODULE_CODE,
                RECENT_OPERATION_LIMIT * 5)) {
            if (ownerUserId != null && !Objects.equals(auditLog.getOperatorId(), ownerUserId)) {
                continue;
            }
            OperationLogVO vo = new OperationLogVO();
            vo.setId(auditLog.getId());
            vo.setOperateType(auditLog.getOperateType());
            vo.setTargetType(auditLog.getTargetType());
            vo.setTargetId(auditLog.getTargetId());
            vo.setTargetName(auditLog.getTargetName());
            vo.setOperatorId(auditLog.getOperatorId());
            vo.setOperateTime(auditLog.getOperateTime());
            vo.setRemark(auditLog.getRemark());
            result.add(vo);
            if (result.size() >= RECENT_OPERATION_LIMIT) {
                break;
            }
        }
        return result;
    }

    private List<NameCountVO> nullSafe(List<NameCountVO> distribution) {
        return distribution == null ? new ArrayList<>() : distribution;
    }
}
