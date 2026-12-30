package com.target.ydbank.config.approval.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.approval.dto.DelegateAddDTO;
import com.target.ydbank.config.approval.dto.DelegateUpdateDTO;
import com.target.ydbank.config.approval.dto.DelegateVO;
import com.target.ydbank.config.approval.entity.PltApprovalDelegate;
import com.target.ydbank.config.approval.enums.DelegateStatus;
import com.target.ydbank.config.approval.mapper.PltApprovalDelegateMapper;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 审批委托实现。
 * <p>
 * 委托期内被委托人可代为处理任务；新增委托前沿被委托人的委托链检测是否回到委托人，杜绝委托成环。
 */
@Service
public class ApprovalDelegateServiceImpl implements ApprovalDelegateService {

    /** 新增委托幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "APPROVAL_DELEGATE_ADD";

    /** 修改委托幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "APPROVAL_DELEGATE_UPDATE";

    /** 撤销委托幂等业务类型 */
    private static final String BIZ_TYPE_REVOKE = "APPROVAL_DELEGATE_REVOKE";

    private final PltApprovalDelegateMapper pltApprovalDelegateMapper;

    private final SysUserMapper sysUserMapper;

    private final StringRedisTemplate redisTemplate;

    public ApprovalDelegateServiceImpl(PltApprovalDelegateMapper pltApprovalDelegateMapper,
                                       SysUserMapper sysUserMapper,
                                       StringRedisTemplate redisTemplate) {
        this.pltApprovalDelegateMapper = pltApprovalDelegateMapper;
        this.sysUserMapper = sysUserMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<DelegateVO> list(String moduleCode) {
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> {
            List<PltApprovalDelegate> delegates = pltApprovalDelegateMapper.selectList(
                    Wrappers.<PltApprovalDelegate>lambdaQuery().orderByDesc(PltApprovalDelegate::getId));
            Map<Long, String> names = loadUserNames(delegates);
            List<DelegateVO> result = new ArrayList<>();
            for (PltApprovalDelegate delegate : delegates) {
                result.add(toVO(delegate, names));
            }
            return result;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(DelegateAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> {
            Long delegatorId = dto.getDelegatorId() == null ? requireUser() : dto.getDelegatorId();
            Long delegateeId = dto.getDelegateeId();
            if (delegateeId == null) {
                throw new BizException(ErrorCode.PARAM_MISSING, "被委托人不能为空");
            }
            if (delegatorId.equals(delegateeId)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "委托人与被委托人不可相同");
            }
            validatePeriod(dto.getStartDate(), dto.getEndDate());
            requireUserExists(delegatorId);
            requireUserExists(delegateeId);
            assertNoCycle(delegatorId, delegateeId);
            PltApprovalDelegate entity = new PltApprovalDelegate();
            entity.setModuleCode(ModuleScope.current());
            entity.setDelegatorId(delegatorId);
            entity.setDelegateeId(delegateeId);
            entity.setBizType(dto.getBizType());
            entity.setStartDate(dto.getStartDate());
            entity.setEndDate(dto.getEndDate());
            entity.setStatus(DelegateStatus.ENABLED.name());
            entity.setRemark(dto.getRemark());
            pltApprovalDelegateMapper.insert(entity);
            return entity.getId();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long delegateId, DelegateUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            PltApprovalDelegate existing = requireDelegate(delegateId);
            validatePeriod(dto.getStartDate(), dto.getEndDate());
            existing.setBizType(dto.getBizType());
            existing.setStartDate(dto.getStartDate());
            existing.setEndDate(dto.getEndDate());
            existing.setRemark(dto.getRemark());
            existing.setVersion(dto.getVersion());
            if (pltApprovalDelegateMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long delegateId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_REVOKE, idempotentKey, () -> {
            PltApprovalDelegate existing = requireDelegate(delegateId);
            if (DelegateStatus.REVOKED.name().equals(existing.getStatus())) {
                return null;
            }
            if (pltApprovalDelegateMapper.casUpdateStatus(delegateId, DelegateStatus.ENABLED.name(),
                    DelegateStatus.REVOKED.name(), UserContextHolder.get()) == 0
                    && pltApprovalDelegateMapper.casUpdateStatus(delegateId, DelegateStatus.DISABLED.name(),
                    DelegateStatus.REVOKED.name(), UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            return null;
        });
    }

    /**
     * 委托链防环：从被委托人出发沿启用中的委托链查找，若能回到委托人即形成环。
     */
    private void assertNoCycle(Long delegatorId, Long delegateeId) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> pending = new ArrayDeque<>();
        pending.add(delegateeId);
        while (!pending.isEmpty()) {
            Long current = pending.poll();
            if (!visited.add(current)) {
                continue;
            }
            if (current.equals(delegatorId)) {
                throw new BizException(ErrorCode.DELEGATE_CYCLE);
            }
            for (PltApprovalDelegate next : pltApprovalDelegateMapper.selectList(
                    Wrappers.<PltApprovalDelegate>lambdaQuery()
                            .eq(PltApprovalDelegate::getDelegatorId, current)
                            .eq(PltApprovalDelegate::getStatus, DelegateStatus.ENABLED.name()))) {
                pending.add(next.getDelegateeId());
            }
        }
    }

    private void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BizException(ErrorCode.PARAM_MISSING, "委托期限不能为空");
        }
        if (endDate.isBefore(startDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "委托结束日期不得早于开始日期");
        }
    }

    private void requireUserExists(Long userId) {
        if (userId == null || sysUserMapper.selectById(userId) == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }

    private Long requireUser() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }

    private PltApprovalDelegate requireDelegate(Long delegateId) {
        PltApprovalDelegate entity = delegateId == null ? null : pltApprovalDelegateMapper.selectById(delegateId);
        if (entity == null) {
            throw new BizException(ErrorCode.DELEGATE_NOT_FOUND);
        }
        return entity;
    }

    private Map<Long, String> loadUserNames(List<PltApprovalDelegate> delegates) {
        Set<Long> userIds = new LinkedHashSet<>();
        for (PltApprovalDelegate delegate : delegates) {
            userIds.add(delegate.getDelegatorId());
            userIds.add(delegate.getDelegateeId());
        }
        Map<Long, String> names = new HashMap<>();
        if (userIds.isEmpty()) {
            return names;
        }
        for (SysUser user : sysUserMapper.selectBatchIds(userIds)) {
            names.put(user.getId(), user.getRealName());
        }
        return names;
    }

    private DelegateVO toVO(PltApprovalDelegate delegate, Map<Long, String> names) {
        DelegateVO vo = new DelegateVO();
        vo.setId(delegate.getId());
        vo.setModuleCode(delegate.getModuleCode());
        vo.setDelegatorId(delegate.getDelegatorId());
        vo.setDelegatorName(names.get(delegate.getDelegatorId()));
        vo.setDelegateeId(delegate.getDelegateeId());
        vo.setDelegateeName(names.get(delegate.getDelegateeId()));
        vo.setBizType(delegate.getBizType());
        vo.setStartDate(delegate.getStartDate());
        vo.setEndDate(delegate.getEndDate());
        vo.setStatus(delegate.getStatus());
        vo.setRemark(delegate.getRemark());
        vo.setVersion(delegate.getVersion());
        return vo;
    }

    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
