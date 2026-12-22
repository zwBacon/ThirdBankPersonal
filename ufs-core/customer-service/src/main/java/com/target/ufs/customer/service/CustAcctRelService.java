package com.target.ufs.customer.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.target.ufs.customer.dto.request.RelPageRequest;
import com.target.ufs.customer.dto.response.RelVO;
import com.target.ufs.customer.entity.CustAcctRelEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface CustAcctRelService extends IService<CustAcctRelEntity> {

    /**
     * 绑定客户与账户关系（新增）
     */
    boolean bindAccount(CustAcctRelEntity entity);

    /**
     * 解绑（逻辑删除，同时记录解绑时间）
     */
    boolean unbindAccount(Long relId);

    /**
     * 更新操作权限（auth_perms 字段）
     */
    boolean updateAuthPerms(Long relId, Map<String, Object> perms);

    /**
     * 更新日限额
     */
    boolean updateDailyLimit(Long relId, BigDecimal dailyLimit);

    /**
     * 分页查询关系列表（按客户ID、账户ID、状态等）
     */
    IPage<RelVO> pageQuery(RelPageRequest request);

    /**
     * 根据客户ID查询其所有绑定账户关系
     */
    List<CustAcctRelEntity> listByCustId(Long custId);

    /**
     * 根据账户ID查询所属客户关系
     */
    List<CustAcctRelEntity> listByAcctId(Long acctId);
}