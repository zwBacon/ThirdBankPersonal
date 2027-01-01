package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocScriptVO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateLogicDTO;
import com.target.ydbank.product.dto.DocTemplateQueryDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;

import java.util.List;

/**
 * 文档模板管理服务（《产品中心》11.6）。
 * <p>
 * 真实业务流：上传文档模板 → 自动识别占位符 → 配置取数逻辑与必需入参 →
 * 解析取数逻辑结果字段 → 建立「结果字段 → 占位符」映射 → 启用。
 */
public interface DocTemplateService {

    /**
     * 上传模板：登记模板文件、自动识别占位符并落库，初始状态为停用。
     *
     * @return 模板 ID
     */
    Long upload(DocTemplateUploadDTO dto, String idempotentKey);

    /**
     * 修改模板：编码与类型不可修改，替换模板文件时重新识别占位符。
     */
    void update(Long templateId, DocTemplateUpdateDTO dto, String idempotentKey);

    /**
     * 配置取数逻辑：绑定已注册脚本并配置其必需入参，入参不完整即拒绝。
     */
    void saveLogic(Long templateId, DocTemplateLogicDTO dto, String idempotentKey);

    /**
     * 建立「结果字段 → 占位符」映射：结果字段须属于取数逻辑解析出的结果字段。
     */
    void mapPlaceholders(Long templateId, List<DocPlaceholderMapDTO> mappings, String idempotentKey);

    /**
     * 启用模板：取数逻辑与必需入参须完整，占位符须全部完成映射且结果字段有效。
     */
    void enable(Long templateId, String idempotentKey);

    /**
     * 停用模板。
     */
    void disable(Long templateId, String idempotentKey);

    /**
     * 删除模板（逻辑删除，已被附件类型引用时拒绝）。
     */
    void delete(Long templateId, String idempotentKey);

    /**
     * 模板详情：含取数逻辑、必需入参、结果字段与占位符映射。
     */
    DocTemplateVO get(Long templateId);

    /**
     * 模板分页。
     */
    Page<DocTemplateVO> page(DocTemplateQueryDTO query);

    /**
     * 已注册取数脚本清单及其结果字段，模板配置只能从中选择。
     *
     * @param prodTypeId 产品类型，用于解析动态输出的脚本结果字段
     */
    List<DocScriptVO> listScripts(Long prodTypeId);

    /**
     * 预览模板：按产品取数渲染正文，未指定产品时返回原始正文与未取数占位符。
     */
    DocTemplateContentVO preview(Long templateId, Long productId);

    /**
     * 下载模板：返回模板原始正文。
     */
    DocTemplateContentVO download(Long templateId);
}
