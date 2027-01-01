package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocScriptVO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateLogicDTO;
import com.target.ydbank.product.dto.DocTemplateQueryDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;
import com.target.ydbank.product.service.DocTemplateService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文档模板管理接口。
 * <p>
 * 依据《产品中心》11.6：上传模板并自动识别占位符 → 配置取数逻辑与必需入参 →
 * 解析结果字段 → 建立「结果字段 → 占位符」映射 → 启用停用、预览、下载、删除。
 * 取数逻辑只能从已注册脚本中选择，运行时禁止执行自由输入 SQL（R-029、R-030）。
 */
@RestController
@RequestMapping("/product/doc-template")
@Validated
public class DocTemplateController {

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final DocTemplateService docTemplateService;

    public DocTemplateController(DocTemplateService docTemplateService) {
        this.docTemplateService = docTemplateService;
    }

    /**
     * 上传模板：登记模板文件并扫描 ${} 占位符。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_CREATE", name = "文档模板上传",
            type = PermissionType.CREATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PostMapping
    public Result<Long> upload(@Valid @RequestBody DocTemplateUploadDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(docTemplateService.upload(dto, idempotentKey));
    }

    /**
     * 修改模板：编码与类型不可修改，传入新的模板文件即重新识别占位符。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_UPDATE", name = "文档模板修改",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PutMapping("/{templateId}")
    public Result<Void> update(@PathVariable("templateId") Long templateId,
                               @Valid @RequestBody DocTemplateUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        docTemplateService.update(templateId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 配置取数逻辑：绑定已注册脚本并配置其必需入参。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_MAPPING", name = "文档模板取数逻辑配置",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PutMapping("/{templateId}/logic")
    public Result<Void> saveLogic(@PathVariable("templateId") Long templateId,
                                  @Valid @RequestBody DocTemplateLogicDTO dto,
                                  @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                  String idempotentKey) {
        docTemplateService.saveLogic(templateId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 映射占位符：建立「结果字段 → 占位符」的对应关系。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_MAPPING", name = "文档模板占位符映射",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PutMapping("/{templateId}/placeholders")
    public Result<Void> mapPlaceholders(@PathVariable("templateId") Long templateId,
                                        @Valid @RequestBody List<DocPlaceholderMapDTO> mappings,
                                        @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                        String idempotentKey) {
        docTemplateService.mapPlaceholders(templateId, mappings, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用模板：取数逻辑与必需入参须完整，占位符须全部完成映射且结果字段有效。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_ENABLE", name = "文档模板启用",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PostMapping("/{templateId}/enable")
    public Result<Void> enable(@PathVariable("templateId") Long templateId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        docTemplateService.enable(templateId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用模板。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_DISABLE", name = "文档模板停用",
            type = PermissionType.UPDATE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @PostMapping("/{templateId}/disable")
    public Result<Void> disable(@PathVariable("templateId") Long templateId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        docTemplateService.disable(templateId, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除模板：已被附件类型引用时拒绝。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_DELETE", name = "文档模板删除",
            type = PermissionType.DELETE, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @DeleteMapping("/{templateId}")
    public Result<Void> delete(@PathVariable("templateId") Long templateId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        docTemplateService.delete(templateId, idempotentKey);
        return Result.ok();
    }

    /**
     * 模板分页查询。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_LIST", name = "文档模板列表查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @GetMapping
    public Result<Page<DocTemplateVO>> page(@Valid DocTemplateQueryDTO query) {
        return Result.ok(docTemplateService.page(query));
    }

    /**
     * 已注册取数脚本清单及其结果字段。
     *
     * @param prodTypeId 产品类型，用于解析动态输出的脚本结果字段
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_SCRIPT_LIST", name = "取数脚本清单查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @GetMapping("/scripts")
    public Result<List<DocScriptVO>> listScripts(
            @RequestParam(value = "prodTypeId", required = false) Long prodTypeId) {
        return Result.ok(docTemplateService.listScripts(prodTypeId));
    }

    /**
     * 模板详情：含占位符清单与未映射数量。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_DETAIL", name = "文档模板详情查询",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @GetMapping("/{templateId}")
    public Result<DocTemplateVO> get(@PathVariable("templateId") Long templateId) {
        return Result.ok(docTemplateService.get(templateId));
    }

    /**
     * 预览模板：按产品取数渲染正文。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_PREVIEW", name = "文档模板预览",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @GetMapping("/{templateId}/preview")
    public Result<DocTemplateContentVO> preview(@PathVariable("templateId") Long templateId,
                                                @RequestParam(value = "productId", required = false) Long productId) {
        return Result.ok(docTemplateService.preview(templateId, productId));
    }

    /**
     * 下载模板：返回模板原始正文。
     */
    @Permission(code = "PRODUCT_DOC_TEMPLATE_DOWNLOAD", name = "文档模板下载",
            type = PermissionType.QUERY, page = "PRODUCT_CONFIG_DOC_TEMPLATE")
    @GetMapping("/{templateId}/download")
    public Result<DocTemplateContentVO> download(@PathVariable("templateId") Long templateId) {
        return Result.ok(docTemplateService.download(templateId));
    }
}
