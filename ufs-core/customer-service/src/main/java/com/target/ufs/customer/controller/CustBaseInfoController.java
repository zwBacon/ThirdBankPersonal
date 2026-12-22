package com.target.ufs.customer.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.target.ufs.customer.common.CustomerMessageConstants;
import com.target.ufs.customer.common.CustomerPathConstants;
import com.target.ufs.customer.common.Result;
import com.target.ufs.customer.dto.request.CustCreateRequest;
import com.target.ufs.customer.dto.request.CustPageRequest;
import com.target.ufs.customer.dto.request.CustUpdateRequest;
import com.target.ufs.customer.dto.response.CustVO;
import com.target.ufs.customer.entity.CustBaseInfoEntity;
import com.target.ufs.customer.service.CustBaseInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping(CustomerPathConstants.BASE_INFO)
@Validated
public class CustBaseInfoController {

    @Autowired
    private CustBaseInfoService custService;

    /**
     * 分页查询客户列表
     */
    @PostMapping(CustomerPathConstants.PAGE)
    public Result<IPage<CustVO>> page(@RequestBody @Valid CustPageRequest request) {
        return Result.success(custService.pageQuery(request));
    }

    /**
     * 根据客户ID查询详情
     */
    @GetMapping(CustomerPathConstants.DETAIL)
    public Result<CustVO> detail(@PathVariable Long custId) {
        CustBaseInfoEntity entity = custService.getCustomerDetail(custId);
        if (entity == null) {
            return Result.error(CustomerMessageConstants.CUSTOMER_NOT_EXIST);
        }
        CustVO vo = new CustVO();
        BeanUtils.copyProperties(entity, vo);
        // 此处可做敏感字段脱敏（如 idNo, mobile）
        return Result.success(vo);
    }

    /**
     * 新增客户
     */
    @PostMapping(CustomerPathConstants.ADD)
    public Result<Boolean> add(@RequestBody @Valid CustCreateRequest request) {
        CustBaseInfoEntity entity = new CustBaseInfoEntity();
        BeanUtils.copyProperties(request, entity);
        // custId 由雪花算法自动生成
        boolean success = custService.createCustomer(entity);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.ADD_CUSTOMER_FAILED);
    }

    /**
     * 更新客户（乐观锁）
     */
    @PutMapping(CustomerPathConstants.UPDATE)
    public Result<Boolean> update(@RequestBody @Valid CustUpdateRequest request) {
        CustBaseInfoEntity entity = new CustBaseInfoEntity();
        BeanUtils.copyProperties(request, entity);
        boolean success = custService.updateCustomer(entity);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.UPDATE_FAILED_RETRY);
    }

    /**
     * 逻辑删除客户
     */
    @DeleteMapping(CustomerPathConstants.DETAIL)
    public Result<Boolean> delete(@PathVariable Long custId) {
        boolean success = custService.deleteCustomer(custId);
        return success ? Result.success(true) : Result.error(CustomerMessageConstants.DELETE_FAILED);
    }

    /**
     * 根据证件类型+证件号查询（用于唯一性校验或详情）
     */
    @GetMapping(CustomerPathConstants.BY_ID)
    public Result<CustVO> getByIdTypeAndIdNo(@RequestParam Integer idType, @RequestParam String idNo) {
        CustBaseInfoEntity entity = custService.getByIdTypeAndIdNo(idType, idNo);
        if (entity == null) {
            return Result.error(CustomerMessageConstants.ID_NOT_FOUND);
        }
        CustVO vo = new CustVO();
        BeanUtils.copyProperties(entity, vo);
        return Result.success(vo);
    }
}