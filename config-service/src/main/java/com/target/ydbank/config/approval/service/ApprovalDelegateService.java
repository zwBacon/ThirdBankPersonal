package com.target.ydbank.config.approval.service;

import com.target.ydbank.config.approval.dto.DelegateAddDTO;
import com.target.ydbank.config.approval.dto.DelegateUpdateDTO;
import com.target.ydbank.config.approval.dto.DelegateVO;

import java.util.List;

/**
 * 审批委托服务：新增、修改、撤销、查询。
 * <p>
 * 依据《平台能力》10.4：委托期内任务同时可由被委托人处理，委托不得形成环。
 */
public interface ApprovalDelegateService {

    /**
     * 查询本模块委托清单。
     */
    List<DelegateVO> list(String moduleCode);

    /**
     * 新增委托：校验委托人与被委托人、期限与委托链不成环。
     */
    Long add(DelegateAddDTO dto, String idempotentKey);

    /**
     * 修改委托：委托人与被委托人不可修改，仅调整期限、业务类型与备注。
     */
    void update(Long delegateId, DelegateUpdateDTO dto, String idempotentKey);

    /**
     * 撤销委托：状态置已撤销。
     */
    void revoke(Long delegateId, String idempotentKey);
}
