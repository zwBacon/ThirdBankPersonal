package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdGenBatch;
import com.target.ydbank.product.entity.PrdGenDetail;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.enums.AttachmentSource;
import com.target.ydbank.product.enums.DocTemplateType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldStage;
import com.target.ydbank.product.enums.GenBatchStatus;
import com.target.ydbank.product.enums.GenDetailStatus;
import com.target.ydbank.product.enums.ProductFileType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdDocPlaceholderMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateMapper;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdGenBatchMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.DocTemplateRenderer;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFieldSupport;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.ProductFileRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 附件生成执行器：按批次逐项生成附件并回写明细与批次进度，失败逐项记录原因（R-028）。
 * <p>
 * 附件类型绑定文档模板时按模板占位符取数渲染（《产品中心》11.6），未绑定模板时
 * 退化为发行要素纯文本；生成成功后登记产品文件（版本与引用保护见 R-032）。
 * 执行器不开启跨步事务：每项明细独立提交，避免对象存储直传占用数据库事务。
 */
@Component
public class ProductAttachmentGenerateWorker {

    /** 生成类型：附件 */
    public static final String GEN_TYPE_ATTACHMENT = "ATTACHMENT";

    /** 批次业务类型 */
    public static final String BIZ_TYPE_ATTACHMENT = "PRODUCT_ATTACHMENT";

    private static final Logger log = LoggerFactory.getLogger(ProductAttachmentGenerateWorker.class);

    private final PrdGenBatchMapper prdGenBatchMapper;

    private final PrdGenDetailMapper prdGenDetailMapper;

    private final PrdProductMapper prdProductMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final PrdFieldDefMapper prdFieldDefMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final PrdDocTemplateMapper prdDocTemplateMapper;

    private final PrdDocPlaceholderMapper prdDocPlaceholderMapper;

    private final DocTemplateRenderer docTemplateRenderer;

    private final ProductFileGateway productFileGateway;

    private final ProductFileRegistry productFileRegistry;

    public ProductAttachmentGenerateWorker(PrdGenBatchMapper prdGenBatchMapper,
                                           PrdGenDetailMapper prdGenDetailMapper,
                                           PrdProductMapper prdProductMapper,
                                           PrdAttachTypeMapper prdAttachTypeMapper,
                                           PrdFieldDefMapper prdFieldDefMapper,
                                           PrdProductExtMapper prdProductExtMapper,
                                           PrdDocTemplateMapper prdDocTemplateMapper,
                                           PrdDocPlaceholderMapper prdDocPlaceholderMapper,
                                           DocTemplateRenderer docTemplateRenderer,
                                           ProductFileGateway productFileGateway,
                                           ProductFileRegistry productFileRegistry) {
        this.prdGenBatchMapper = prdGenBatchMapper;
        this.prdGenDetailMapper = prdGenDetailMapper;
        this.prdProductMapper = prdProductMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.prdFieldDefMapper = prdFieldDefMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.prdDocTemplateMapper = prdDocTemplateMapper;
        this.prdDocPlaceholderMapper = prdDocPlaceholderMapper;
        this.docTemplateRenderer = docTemplateRenderer;
        this.productFileGateway = productFileGateway;
        this.productFileRegistry = productFileRegistry;
    }

    /**
     * 执行批次：待执行明细逐项生成，结束后按成功/失败数量判定批次状态。
     */
    public void process(Long batchId) {
        PrdGenBatch batch = batchId == null ? null : prdGenBatchMapper.selectById(batchId);
        if (batch == null) {
            return;
        }
        LocalDateTime startTime = LocalDateTime.now();
        batch.setStatus(GenBatchStatus.RUNNING.name());
        batch.setStartTime(startTime);
        prdGenBatchMapper.updateById(batch);

        PrdProduct product = batch.getProductId() == null ? null : prdProductMapper.selectById(batch.getProductId());
        Map<String, String> values = product == null ? Map.of() : collectValues(product);
        List<PrdFieldDef> defs = product == null ? List.of()
                : prdFieldDefMapper.selectByTypeAndVersion(product.getProdTypeId(), product.getFieldVersion());
        for (PrdGenDetail detail : prdGenDetailMapper.selectByBatch(batchId)) {
            if (!GenDetailStatus.PENDING.name().equals(detail.getStatus())) {
                continue;
            }
            generateDetail(detail, product, defs, values);
        }
        finishBatch(batch);
    }

    private void generateDetail(PrdGenDetail detail, PrdProduct product, List<PrdFieldDef> defs,
                                Map<String, String> values) {
        LocalDateTime startTime = LocalDateTime.now();
        detail.setStatus(GenDetailStatus.RUNNING.name());
        detail.setStartTime(startTime);
        prdGenDetailMapper.updateById(detail);
        try {
            PrdAttachType attachType = detail.getAttachTypeId() == null ? null
                    : prdAttachTypeMapper.selectById(detail.getAttachTypeId());
            String attachName = attachType == null ? detail.getAttachCode() : attachType.getAttachName();
            String fileName = product.getProdName() + "-" + attachName + ".txt";
            String content = attachType != null && attachType.getDocTemplateId() != null
                    ? renderTemplate(attachType.getDocTemplateId(), product, values)
                    : buildContent(attachName, product, defs, values);
            Long fileId = productFileGateway.generateAttachmentFile(fileName, content, product.getId(),
                    product.getProdCode(), detail.getAttachCode());
            productFileRegistry.register(product.getId(),
                    ProductConstants.FILE_CODE_ATTACHMENT + product.getId() + "_" + detail.getAttachCode(),
                    fileName, ProductFileType.ATTACHMENT, detail.getAttachCode(),
                    AttachmentSource.GENERATED.name(), fileId);
            detail.setStatus(GenDetailStatus.SUCCESS.name());
            detail.setFileId(fileId);
            detail.setFailReason(null);
        } catch (RuntimeException ex) {
            log.warn("产品[{}]附件[{}]生成失败：{}", detail.getProductId(), detail.getAttachCode(), ex.getMessage());
            detail.setStatus(GenDetailStatus.FAILED.name());
            detail.setFailReason(truncate(ex.getMessage()));
        }
        detail.setEndTime(LocalDateTime.now());
        prdGenDetailMapper.updateById(detail);
    }

    /**
     * 模板渲染：仅启用中的可生成模板参与附件生成，占位符按映射取数替换（《产品中心》11.6）。
     */
    private String renderTemplate(Long docTemplateId, PrdProduct product, Map<String, String> values) {
        PrdDocTemplate template = prdDocTemplateMapper.selectById(docTemplateId);
        if (template == null) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_NOT_FOUND);
        }
        if (!EnableStatus.ENABLED.name().equals(template.getStatus())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "文档模板未启用：" + template.getTemplateName());
        }
        if (!DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_TYPE_NOT_GENERATABLE);
        }
        List<PrdDocPlaceholder> placeholders = prdDocPlaceholderMapper.selectByTemplate(docTemplateId);
        return docTemplateRenderer.render(template, placeholders, values, product.getId());
    }

    /**
     * 批次收尾：全部成功 / 部分成功 / 全部失败（《附录 B.4》）。
     */
    private void finishBatch(PrdGenBatch batch) {
        List<PrdGenDetail> details = prdGenDetailMapper.selectByBatch(batch.getId());
        int success = 0;
        int fail = 0;
        for (PrdGenDetail detail : details) {
            if (GenDetailStatus.SUCCESS.name().equals(detail.getStatus())) {
                success++;
            } else if (GenDetailStatus.FAILED.name().equals(detail.getStatus())) {
                fail++;
            }
        }
        GenBatchStatus status;
        if (fail == 0) {
            status = GenBatchStatus.SUCCESS;
        } else if (success == 0) {
            status = GenBatchStatus.FAILED;
        } else {
            status = GenBatchStatus.PARTIAL;
        }
        batch.setSuccessCount(success);
        batch.setFailCount(fail);
        batch.setTotalCount(details.size());
        batch.setStatus(status.name());
        batch.setEndTime(LocalDateTime.now());
        prdGenBatchMapper.updateById(batch);
    }

    private Map<String, String> collectValues(PrdProduct product) {
        Map<String, String> values = new LinkedHashMap<>(ProductFieldSupport.collectBaseValues(product));
        for (PrdProductExt ext : prdProductExtMapper.selectByProduct(product.getId())) {
            values.put(ext.getFieldCode(), ext.getFieldValue());
        }
        return values;
    }

    private String buildContent(String attachName, PrdProduct product, List<PrdFieldDef> defs,
                                Map<String, String> values) {
        StringBuilder content = new StringBuilder();
        content.append(attachName).append('\n');
        content.append("产品代码：").append(product.getProdCode()).append('\n');
        content.append("产品名称：").append(product.getProdName()).append('\n');
        for (PrdFieldDef def : defs) {
            if (!FieldStage.ISSUE.name().equals(def.getStage())) {
                continue;
            }
            String value = values.get(def.getFieldCode());
            content.append(def.getFieldName()).append("：").append(value == null ? "" : value).append('\n');
        }
        return content.toString();
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }
}
