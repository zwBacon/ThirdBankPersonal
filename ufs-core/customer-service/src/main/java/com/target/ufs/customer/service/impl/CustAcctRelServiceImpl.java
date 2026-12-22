package com.target.ufs.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.target.ufs.customer.common.CustomerConstants;
import com.target.ufs.customer.common.enums.RelStatusEnum;
import com.target.ufs.customer.dto.request.RelPageRequest;
import com.target.ufs.customer.dto.response.RelVO;
import com.target.ufs.customer.entity.CustAcctRelEntity;
import com.target.ufs.customer.mapper.CustAcctRelMapper;
import com.target.ufs.customer.service.CustAcctRelService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CustAcctRelServiceImpl extends ServiceImpl<CustAcctRelMapper, CustAcctRelEntity> implements CustAcctRelService {

    @Override
    @Transactional
    public boolean bindAccount(CustAcctRelEntity entity) {
        // 设置绑定时间（如果前端没传）
        if (entity.getBindTime() == null) {
            entity.setBindTime(LocalDateTime.now());
        }
        // 默认状态为有效 (1)
        if (entity.getRelStatus() == null) {
            entity.setRelStatus(RelStatusEnum.VALID.getCode());
        }
        // 默认日限额为 0（不限）
        if (entity.getDailyLimit() == null) {
            entity.setDailyLimit(BigDecimal.ZERO);
        }
        // 默认版本号为 1（乐观锁初始值）
        entity.setVersion(CustomerConstants.INITIAL_VERSION);
        // 逻辑删除默认为 0（未删除）
        return this.save(entity);
    }

    @Override
    @Transactional
    public boolean unbindAccount(Long relId) {
        // 逻辑删除 + 记录解绑时间
        CustAcctRelEntity entity = new CustAcctRelEntity();
        entity.setRelId(relId);
        entity.setUnbindTime(LocalDateTime.now());
        entity.setRelStatus(RelStatusEnum.INVALID.getCode()); // 状态置为无效
        // 由于使用了 @TableLogic，执行 removeById 会触发逻辑删除。
        // 但如果想在删除同时更新其他字段，用 updateById 手动设置 isDeleted=1 更好。
        // 推荐：先查询再更新，或者直接使用 update 方法
        entity.setIsDeleted(CustomerConstants.LOGIC_DELETED); // 手动触发逻辑删除（@TableLogic 会让 update 时自动拼接条件）
        return this.updateById(entity);
        // 注意：如果直接用 removeById(relId)，只会将 is_deleted 置为 1，无法同时更新 unbind_time 和 rel_status
        // 所以这里用 updateById 更稳妥。
    }

    @Override
    @Transactional
    public boolean updateAuthPerms(Long relId, Map<String, Object> perms) {
        CustAcctRelEntity entity = new CustAcctRelEntity();
        entity.setRelId(relId);
        entity.setAuthPerms(perms);
        // 乐观锁 version 会自动 +1，更新时若 version 不匹配会失败
        return this.updateById(entity);
    }

    @Override
    @Transactional
    public boolean updateDailyLimit(Long relId, BigDecimal dailyLimit) {
        CustAcctRelEntity entity = new CustAcctRelEntity();
        entity.setRelId(relId);
        entity.setDailyLimit(dailyLimit);
        return this.updateById(entity);
    }

    @Override
    public IPage<RelVO> pageQuery(RelPageRequest request) {
        Page<CustAcctRelEntity> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<CustAcctRelEntity> wrapper = new LambdaQueryWrapper<>();
        // 逻辑删除过滤（@TableLogic 自动处理，可省略，但为了明确，可加上条件）
        wrapper.eq(CustAcctRelEntity::getIsDeleted, CustomerConstants.LOGIC_NOT_DELETED);

        // 客户ID精确查询
        if (request.getCustId() != null) {
            wrapper.eq(CustAcctRelEntity::getCustId, request.getCustId());
        }
        // 账户ID精确查询
        if (request.getAcctId() != null) {
            wrapper.eq(CustAcctRelEntity::getAcctId, request.getAcctId());
        }
        // 角色筛选
        if (request.getAcctRole() != null) {
            wrapper.eq(CustAcctRelEntity::getAcctRole, request.getAcctRole());
        }
        // 状态筛选
        if (request.getRelStatus() != null) {
            wrapper.eq(CustAcctRelEntity::getRelStatus, request.getRelStatus());
        }
        // 是否主账户
        if (request.getIsPrimary() != null) {
            wrapper.eq(CustAcctRelEntity::getIsPrimary, request.getIsPrimary());
        }

        wrapper.orderByDesc(CustAcctRelEntity::getCreateTime);

        IPage<CustAcctRelEntity> entityPage = this.page(page, wrapper);

        // 转 VO
        return entityPage.convert(entity -> {
            RelVO vo = new RelVO();
            BeanUtils.copyProperties(entity, vo);
            return vo;
        });
    }

    @Override
    public List<CustAcctRelEntity> listByCustId(Long custId) {
        LambdaQueryWrapper<CustAcctRelEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CustAcctRelEntity::getCustId, custId)
               .eq(CustAcctRelEntity::getIsDeleted, CustomerConstants.LOGIC_NOT_DELETED)
               .orderByDesc(CustAcctRelEntity::getIsPrimary); // 主账户在前
        return this.list(wrapper);
    }

    @Override
    public List<CustAcctRelEntity> listByAcctId(Long acctId) {
        LambdaQueryWrapper<CustAcctRelEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CustAcctRelEntity::getAcctId, acctId)
               .eq(CustAcctRelEntity::getIsDeleted, CustomerConstants.LOGIC_NOT_DELETED);
        return this.list(wrapper);
    }
}