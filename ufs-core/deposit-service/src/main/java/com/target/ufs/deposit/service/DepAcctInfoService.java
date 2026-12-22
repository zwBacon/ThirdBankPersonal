package com.target.ufs.deposit.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.deposit.dto.request.AcctPageRequest;
import com.target.ufs.deposit.dto.response.AcctVO;
import com.target.ufs.deposit.entity.DepAcctInfoEntity;

import java.math.BigDecimal;

public interface DepAcctInfoService extends IService<DepAcctInfoEntity> {

    /**
     * 分页查询账户列表
     */
    IPage<AcctVO> pageQuery(AcctPageRequest request);

    /**
     * 开户（新增账户）
     */
    boolean openAccount(DepAcctInfoEntity entity);

    /**
     * 更新账户基础信息（不含余额、冻结金额、版本号）
     * 仅用于更新非资金字段
     */
    boolean updateAccountInfo(DepAcctInfoEntity entity);

    /**
     * ⭐ 存款入账（增加余额）
     * 乐观锁保证并发安全
     */
    boolean deposit(Long acctId, BigDecimal amount, String txnDesc);

    /**
     * ⭐ 取款扣账（减少余额）
     * 校验可用余额是否充足
     */
    boolean withdraw(Long acctId, BigDecimal amount, String txnDesc);

    /**
     * ⭐ 冻结金额（余额不动，冻结部分不可用）
     */
    boolean freeze(Long acctId, BigDecimal amount);

    /**
     * ⭐ 解冻金额（减少冻结，增加可用）
     */
    boolean unfreeze(Long acctId, BigDecimal amount);

    /**
     * 销户（逻辑删除 + 状态变更）
     */
    boolean closeAccount(Long acctId);

    /**
     * 查询账户详情（含乐观锁版本号）
     */
    DepAcctInfoEntity getAccountDetail(Long acctId);

}