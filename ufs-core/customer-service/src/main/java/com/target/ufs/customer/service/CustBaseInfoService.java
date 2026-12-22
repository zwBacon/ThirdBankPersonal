package com.target.ufs.customer.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.customer.dto.request.CustPageRequest;
import com.target.ufs.customer.dto.response.CustVO;
import com.target.ufs.customer.entity.CustBaseInfoEntity;

public interface CustBaseInfoService extends IService<CustBaseInfoEntity> {

    /**
     * 分页查询客户列表（支持姓名、证件号、手机号模糊搜索）
     */
    IPage<CustVO> pageQuery(CustPageRequest request);

    /**
     * 根据证件类型+证件号查询客户（唯一索引）
     */
    CustBaseInfoEntity getByIdTypeAndIdNo(Integer idType, String idNo);

    /**
     * 新增客户（自动生成 custId）
     */
    boolean createCustomer(CustBaseInfoEntity entity);

    /**
     * 更新客户（乐观锁保证并发安全）
     */
    boolean updateCustomer(CustBaseInfoEntity entity);

    /**
     * 逻辑删除客户（按ID）
     */
    boolean deleteCustomer(Long custId);

    /**
     * 根据客户ID查询详情（含脱敏处理，但在本层只返回实体）
     */
    CustBaseInfoEntity getCustomerDetail(Long custId);
}