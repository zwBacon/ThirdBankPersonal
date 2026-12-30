package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.ParamUpdateDTO;
import com.target.ydbank.config.platform.dto.ParamVO;

import java.util.List;

/**
 * 参数管理：查询本模块参数清单、修改参数值。
 * <p>
 * 依据《平台能力》9.4：参数键不可改、值可改，变更留审计；查询按 module_code 隔离（R-021）。
 */
public interface PlatformParamService {

    /**
     * 查询参数清单，按排序号升序。
     *
     * @param moduleCode 目标模块，为空取当前模块；其他模块仅超级管理员可查
     */
    List<ParamVO> list(String moduleCode);

    /**
     * 修改参数值：参数键不可改，只读参数拒绝修改。
     */
    ParamVO updateValue(Long paramId, ParamUpdateDTO dto, String idempotentKey);

    /**
     * 按参数键读取参数值，模块内不存在时返回空。
     */
    String getValue(String paramKey);
}
