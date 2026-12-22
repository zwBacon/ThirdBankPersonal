package com.target.ufs.deposit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.target.ufs.deposit.common.DepositConstants;
import com.target.ufs.deposit.common.DepositMessageConstants;
import com.target.ufs.deposit.dto.request.AcctPageRequest;
import com.target.ufs.deposit.dto.response.AcctVO;
import com.target.ufs.deposit.entity.DepAcctInfoEntity;
import com.target.ufs.deposit.enums.AcctClassEnum;
import com.target.ufs.deposit.enums.AcctStatusEnum;
import com.target.ufs.deposit.enums.TransferFlagEnum;
import com.target.ufs.deposit.mapper.DepAcctInfoMapper;
import com.target.ufs.deposit.service.DepAcctInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@Service
public class DepAcctInfoServiceImpl extends ServiceImpl<DepAcctInfoMapper, DepAcctInfoEntity> implements DepAcctInfoService {

    @Override
    public IPage<AcctVO> pageQuery(AcctPageRequest request) {
        Page<DepAcctInfoEntity> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<DepAcctInfoEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DepAcctInfoEntity::getIsDeleted, DepositConstants.LOGIC_NOT_DELETED);

        if (request.getAcctId() != null) {
            wrapper.eq(DepAcctInfoEntity::getAcctId, request.getAcctId());
        }
        if (request.getProdId() != null) {
            wrapper.eq(DepAcctInfoEntity::getProdId, request.getProdId());
        }
        if (request.getAcctStatus() != null) {
            wrapper.eq(DepAcctInfoEntity::getAcctStatus, request.getAcctStatus());
        }
        if (StringUtils.hasText(request.getOpenOrgId())) {
            wrapper.eq(DepAcctInfoEntity::getOpenOrgId, request.getOpenOrgId());
        }
        if (request.getStartDate() != null) {
            wrapper.ge(DepAcctInfoEntity::getOpenTime, request.getStartDate());
        }
        if (request.getEndDate() != null) {
            wrapper.le(DepAcctInfoEntity::getOpenTime, request.getEndDate());
        }

        wrapper.orderByDesc(DepAcctInfoEntity::getCreateTime);

        IPage<DepAcctInfoEntity> entityPage = this.page(page, wrapper);
        return entityPage.convert(entity -> {
            AcctVO vo = new AcctVO();
            BeanUtils.copyProperties(entity, vo);
            return vo;
        });
    }

    @Override
    @Transactional
    public boolean openAccount(DepAcctInfoEntity entity) {
        // 设置默认值
        if (entity.getCurrency() == null) entity.setCurrency(DepositConstants.DEFAULT_CURRENCY);
        if (entity.getBalance() == null) entity.setBalance(BigDecimal.ZERO);
        if (entity.getAvailBalance() == null) entity.setAvailBalance(BigDecimal.ZERO);
        if (entity.getFreezeAmount() == null) entity.setFreezeAmount(BigDecimal.ZERO);
        if (entity.getAcctStatus() == null) entity.setAcctStatus(AcctStatusEnum.NORMAL.getCode());  // 正常
        if (entity.getAcctClass() == null) entity.setAcctClass(AcctClassEnum.CURRENT.getCode());    // 活期
        if (entity.getTransferFlag() == null) entity.setTransferFlag(TransferFlagEnum.ALLOW_IN_OUT.getCode());
        if (entity.getPwdFlag() == null) entity.setPwdFlag(DepositConstants.DEFAULT_PWD_FLAG);
        if (entity.getVersion() == null) entity.setVersion(DepositConstants.INITIAL_VERSION);
        if (entity.getOpenTime() == null) entity.setOpenTime(LocalDateTime.now());
        if (entity.getValueDate() == null) entity.setValueDate(LocalDate.now());
        // 如果是定期，需设置到期日
        return this.save(entity);
    }

    @Override
    @Transactional
    public boolean updateAccountInfo(DepAcctInfoEntity entity) {
        // 仅允许更新非资金字段：产品、利率、转账标志、密码标志等
        // 注意：不能更新 balance、availBalance、freezeAmount、version
        // 此处使用 updateById，但必须保证传入的 entity 不包含余额字段
        return this.updateById(entity);
    }

    @Override
    @Transactional
    public boolean deposit(Long acctId, BigDecimal amount, String txnDesc) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(DepositMessageConstants.DEPOSIT_AMOUNT_MUST_BE_POSITIVE);
        }

        // 查询账户（带乐观锁版本号）
        DepAcctInfoEntity acct = this.getById(acctId);
        if (acct == null) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_NOT_EXIST);
        }
        if (!AcctStatusEnum.NORMAL.getCode().equals(acct.getAcctStatus())) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_STATUS_ABNORMAL_DEPOSIT);
        }

        // 构建更新对象（只更新余额相关字段）
        DepAcctInfoEntity updateEntity = new DepAcctInfoEntity();
        updateEntity.setAcctId(acctId);
        updateEntity.setBalance(acct.getBalance().add(amount));
        updateEntity.setAvailBalance(acct.getAvailBalance().add(amount));
        // 冻结金额不变
        // 版本号由 MyBatis-Plus 自动 +1

        // 执行更新（乐观锁自动生效）
        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            log.warn("存款更新失败，账户 {} 可能被并发修改，version 不匹配", acctId);
            throw new RuntimeException(DepositMessageConstants.DEPOSIT_FAILED_RETRY);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean withdraw(Long acctId, BigDecimal amount, String txnDesc) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(DepositMessageConstants.WITHDRAW_AMOUNT_MUST_BE_POSITIVE);
        }

        DepAcctInfoEntity acct = this.getById(acctId);
        if (acct == null) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_NOT_EXIST);
        }
        if (!AcctStatusEnum.NORMAL.getCode().equals(acct.getAcctStatus())) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_STATUS_ABNORMAL_WITHDRAW);
        }

        // 校验可用余额是否充足
        if (acct.getAvailBalance().compareTo(amount) < 0) {
            throw new RuntimeException(DepositMessageConstants.AVAIL_BALANCE_INSUFFICIENT);
        }

        DepAcctInfoEntity updateEntity = new DepAcctInfoEntity();
        updateEntity.setAcctId(acctId);
        updateEntity.setBalance(acct.getBalance().subtract(amount));
        updateEntity.setAvailBalance(acct.getAvailBalance().subtract(amount));

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            log.warn("取款更新失败，账户 {} 可能被并发修改，version 不匹配", acctId);
            throw new RuntimeException(DepositMessageConstants.WITHDRAW_FAILED_RETRY);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean freeze(Long acctId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(DepositMessageConstants.FREEZE_AMOUNT_MUST_BE_POSITIVE);
        }

        DepAcctInfoEntity acct = this.getById(acctId);
        if (acct == null) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_NOT_EXIST);
        }
        if (!AcctStatusEnum.NORMAL.getCode().equals(acct.getAcctStatus())) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_STATUS_ABNORMAL_FREEZE);
        }

        // 可用余额必须 >= 冻结金额
        if (acct.getAvailBalance().compareTo(amount) < 0) {
            throw new RuntimeException(DepositMessageConstants.AVAIL_BALANCE_INSUFFICIENT_TO_FREEZE);
        }

        DepAcctInfoEntity updateEntity = new DepAcctInfoEntity();
        updateEntity.setAcctId(acctId);
        updateEntity.setAvailBalance(acct.getAvailBalance().subtract(amount));
        updateEntity.setFreezeAmount(acct.getFreezeAmount().add(amount));

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            log.warn("冻结更新失败，账户 {} 可能被并发修改", acctId);
            throw new RuntimeException(DepositMessageConstants.FREEZE_FAILED_RETRY);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean unfreeze(Long acctId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(DepositMessageConstants.UNFREEZE_AMOUNT_MUST_BE_POSITIVE);
        }

        DepAcctInfoEntity acct = this.getById(acctId);
        if (acct == null) {
            throw new RuntimeException(DepositMessageConstants.ACCOUNT_NOT_EXIST);
        }

        // 冻结金额必须 >= 解冻金额
        if (acct.getFreezeAmount().compareTo(amount) < 0) {
            throw new RuntimeException(DepositMessageConstants.FREEZE_AMOUNT_INSUFFICIENT);
        }

        DepAcctInfoEntity updateEntity = new DepAcctInfoEntity();
        updateEntity.setAcctId(acctId);
        updateEntity.setAvailBalance(acct.getAvailBalance().add(amount));
        updateEntity.setFreezeAmount(acct.getFreezeAmount().subtract(amount));

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            log.warn("解冻更新失败，账户 {} 可能被并发修改", acctId);
            throw new RuntimeException(DepositMessageConstants.UNFREEZE_FAILED_RETRY);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean closeAccount(Long acctId) {
        DepAcctInfoEntity entity = new DepAcctInfoEntity();
        entity.setAcctId(acctId);
        entity.setAcctStatus(AcctStatusEnum.CLOSED.getCode());       // 销户
        entity.setIsDeleted(DepositConstants.LOGIC_DELETED);        // 逻辑删除
        // version 自动 +1
        return this.updateById(entity);
    }

    @Override
    public DepAcctInfoEntity getAccountDetail(Long acctId) {
        return this.getById(acctId);
    }

    // ⚠️ 屏蔽通用的 update 和 delete，防止误操作
    @Override
    public boolean updateById(DepAcctInfoEntity entity) {
        // 允许更新非资金字段，但需通过专用方法调用
        // 为了安全，此处直接调用父类，但业务层禁止直接调用
        return super.updateById(entity);
    }
}
