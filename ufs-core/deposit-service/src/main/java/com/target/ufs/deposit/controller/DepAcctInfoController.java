package com.target.ufs.deposit.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.target.ufs.deposit.common.DepositConstants;
import com.target.ufs.deposit.common.DepositMessageConstants;
import com.target.ufs.deposit.common.DepositPathConstants;
import com.target.ufs.deposit.common.Result;
import com.target.ufs.deposit.dto.request.*;
import com.target.ufs.deposit.dto.response.AcctVO;
import com.target.ufs.deposit.entity.DepAcctInfoEntity;
import com.target.ufs.deposit.service.DepAcctInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.math.BigDecimal;

@RestController
@RequestMapping(DepositPathConstants.ACCOUNT_BASE)
@Validated
public class DepAcctInfoController {

    @Autowired
    private DepAcctInfoService acctService;

    /**
     * 分页查询账户列表
     */
    @PostMapping(DepositPathConstants.PAGE)
    public Result<IPage<AcctVO>> page(@RequestBody @Valid AcctPageRequest request) {
        return Result.success(acctService.pageQuery(request));
    }

    /**
     * 查询账户详情
     */
    @GetMapping(DepositPathConstants.DETAIL)
    public Result<AcctVO> detail(@PathVariable Long acctId) {
        DepAcctInfoEntity entity = acctService.getAccountDetail(acctId);
        if (entity == null) {
            return Result.error(DepositMessageConstants.ACCOUNT_NOT_EXIST);
        }
        AcctVO vo = new AcctVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }

    /**
     * 开户
     */
    @PostMapping(DepositPathConstants.OPEN)
    public Result<Boolean> open(@RequestBody @Valid AcctCreateRequest request) {
        DepAcctInfoEntity entity = new DepAcctInfoEntity();
        BeanUtils.copyProperties(request, entity);
        // 如果有初始存款，同时入账
        boolean success = acctService.openAccount(entity);
        if (success && request.getInitialDeposit() != null && request.getInitialDeposit().compareTo(BigDecimal.ZERO) > 0) {
            // 开户成功后立即存入初始金额
            acctService.deposit(entity.getAcctId(), request.getInitialDeposit(), DepositConstants.EMPTY_TXN_DESC);
        }
        return success ? Result.success(true) : Result.error(DepositMessageConstants.OPEN_ACCOUNT_FAILED);
    }

    /**
     * 更新账户信息（非资金字段）
     */
    @PutMapping(DepositPathConstants.UPDATE)
    public Result<Boolean> update(@RequestBody @Valid AcctUpdateRequest request) {
        DepAcctInfoEntity entity = new DepAcctInfoEntity();
        BeanUtils.copyProperties(request, entity);
        boolean success = acctService.updateAccountInfo(entity);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.UPDATE_FAILED_RETRY);
    }

    /**
     * ⭐ 存款入账
     */
    @PostMapping(DepositPathConstants.DEPOSIT)
    public Result<Boolean> deposit(@RequestBody @Valid BalanceChangeRequest request) {
        boolean success = acctService.deposit(request.getAcctId(), request.getAmount(), DepositConstants.EMPTY_TXN_DESC);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.DEPOSIT_OP_FAILED);
    }

    /**
     * ⭐ 取款扣账
     */
    @PostMapping(DepositPathConstants.WITHDRAW)
    public Result<Boolean> withdraw(@RequestBody @Valid BalanceChangeRequest request) {
        boolean success = acctService.withdraw(request.getAcctId(), request.getAmount(), DepositConstants.EMPTY_TXN_DESC);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.WITHDRAW_OP_FAILED);
    }

    /**
     * ⭐ 冻结金额
     */
    @PostMapping(DepositPathConstants.FREEZE)
    public Result<Boolean> freeze(@RequestBody @Valid FreezeRequest request) {
        boolean success = acctService.freeze(request.getAcctId(), request.getAmount());
        return success ? Result.success(true) : Result.error(DepositMessageConstants.FREEZE_OP_FAILED);
    }

    /**
     * ⭐ 解冻金额
     */
    @PostMapping(DepositPathConstants.UNFREEZE)
    public Result<Boolean> unfreeze(@RequestBody @Valid FreezeRequest request) {
        boolean success = acctService.unfreeze(request.getAcctId(), request.getAmount());
        return success ? Result.success(true) : Result.error(DepositMessageConstants.UNFREEZE_OP_FAILED);
    }

    /**
     * 销户
     */
    @DeleteMapping(DepositPathConstants.CLOSE)
    public Result<Boolean> close(@PathVariable Long acctId) {
        boolean success = acctService.closeAccount(acctId);
        return success ? Result.success(true) : Result.error(DepositMessageConstants.CLOSE_ACCOUNT_FAILED);
    }
}
