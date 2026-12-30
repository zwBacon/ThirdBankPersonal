package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocScriptVO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateQueryDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;

import java.util.List;

/**
 * 文档模板管理服务（《产品中心》11.6）。
 * <p>
 * 上传模板 → 扫描 ${} 占位符 → 绑定取数脚本与参数 → 映射字段 → 启用停用、预览、下载、删除。
 */
public interface DocTemplateService {

    /**
     * 上传模板：登记模板文件、扫描占位符并落库，初始状态为停用。
     *
     * @return 模板 ID
     */
    Long upload(DocTemplateUploadDTO dto, String idempotentKey);

    /**
     * 修改模板：编码与类型不可修改，传入正文时重新扫描占位符并重置映射。
     */
    void update(Long templateId, DocTemplateUpdateDTO dto, String idempotentKey);

    /**
     * 映射占位符：声明取数来源与映射字段。
     */
    void mapPlaceholders(Long templateId, List<DocPlaceholderMapDTO> mappings, String idempotentKey);

    /**
     * 启用模板：占位符必须全部完成映射，可生成模板必须绑定已注册脚本。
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
     * 模板详情：含占位符清单与未映射数量。
     */
    DocTemplateVO get(Long templateId);

    /**
     * 模板分页。
     */
    Page<DocTemplateVO> page(DocTemplateQueryDTO query);

    /**
     * 已注册取数脚本清单，模板配置只能从中选择。
     */
    List<DocScriptVO> listScripts();

    /**
     * 预览模板：按产品取数渲染正文，产品为空时仅替换常量。
     */
    DocTemplateContentVO preview(Long templateId, Long productId);

    /**
     * 下载模板：返回模板原始正文。
     */
    DocTemplateContentVO download(Long templateId);
}
