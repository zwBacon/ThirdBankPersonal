package com.target.ufs.customer.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.target.ufs.customer.common.CustomerMessageConstants;
import com.target.ufs.customer.common.CustomerPathConstants;
import com.target.ufs.customer.common.Result;
import com.target.ufs.customer.dto.request.RelBindRequest;
import com.target.ufs.customer.dto.request.RelPageRequest;
import com.target.ufs.customer.dto.request.RelUnbindRequest;
import com.target.ufs.customer.dto.request.RelUpdatePermsRequest;
import com.target.ufs.customer.dto.response.RelVO;
import com.target.ufs.customer.entity.CustAcctRelEntity;
import com.target.ufs.customer.service.CustAcctRelService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(CustomerPathConstants.ACCOUNT_RELATIONS)
@Validated
public class CustAcctRelController {

    @Autowired
    private CustAcctRelService relService;

    /**
     * 分页查询关系列表
     */
    @PostMapping(CustomerPathConstants.PAGE)
    public Result<IPage<RelVO>> page(@RequestBody @Valid RelPageRequest request) {
        return Result.success(relService.pageQuery(request));
    }

    /**
     * 根据关系ID查询详情
     */
    @GetMapping(CustomerPathConstants.REL_DETAIL)
    public Result<RelVO> detail(@PathVariable Long relId) {
        CustAcctRelEntity entity = relService.getById(relId);
        if (entity == null) {
            return Result.error(CustomerMessageConstants.REL_NOT_EXIST);
        }
        RelVO vo = new RelVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }

    /**
     * 绑定账户（新增关系）
     */
    @PostMapping(CustomerPathConstants.BIND)
    public Result<Boolean> bind(@RequestBody @Valid RelBindRequest request) {
        CustAcctRelEntity entity = new CustAcctRelEntity();
        BeanUtils.copyProperties(request, entity);
        // 注：relId 由雪花算法自动生成
        boolean success = relService.bindAccount(entity);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.BIND_FAILED);
    }

    /**
     * 解绑账户（逻辑删除）
     */
    @PutMapping(CustomerPathConstants.UNBIND)
    public Result<Boolean> unbind(@PathVariable Long relId) {
        boolean success = relService.unbindAccount(relId);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.UNBIND_FAILED);
    }

    /**
     * 更新操作权限（auth_perms JSONB）
     */
    @PutMapping(CustomerPathConstants.AUTH_PERMS)
    public Result<Boolean> updateAuthPerms(@RequestBody @Valid RelUpdatePermsRequest request) {
        boolean success = relService.updateAuthPerms(request.getRelId(), request.getAuthPerms());
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.AUTH_PERMS_UPDATE_FAILED);
    }

    /**
     * 更新日限额
     */
    @PutMapping(CustomerPathConstants.DAILY_LIMIT)
    public Result<Boolean> updateDailyLimit(@RequestParam Long relId, @RequestParam BigDecimal dailyLimit) {
        boolean success = relService.updateDailyLimit(relId, dailyLimit);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.DAILY_LIMIT_UPDATE_FAILED);
    }

    /**
     * 查询客户下所有关联账户
     */
    @GetMapping(CustomerPathConstants.BY_CUSTOMER)
    public Result<List<CustAcctRelEntity>> listByCustomer(@PathVariable Long custId) {
        return Result.success(relService.listByCustId(custId));
    }

    /**
     * 查询账户下所有关联客户
     */
    @GetMapping(CustomerPathConstants.BY_ACCOUNT)
    public Result<List<CustAcctRelEntity>> listByAccount(@PathVariable Long acctId) {
        return Result.success(relService.listByAcctId(acctId));
    }
}