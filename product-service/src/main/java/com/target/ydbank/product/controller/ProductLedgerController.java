package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.ProductDetailVO;
import com.target.ydbank.product.dto.ProductQueryDTO;
import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.dto.ProductVO;
import com.target.ydbank.product.service.ProductService;
import jakarta.servlet.http.HttpServletResponse;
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
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * 产品台账与申报接口。
 * <p>
 * 依据《产品中心》11.3、11.4：台账多条件查询、详情、导出与提交审批；
 * 新建产品支持保存草稿、续写草稿与提交申报。写操作统一携带幂等键（R-035）。
 * <p>
 * 队列动作由台账返回：续写草稿、发行补充、文件管理、提交审批、上下架、产品变更；
 * 「提交审批」仅在待审批且存在可用模板时出现在动作清单中。
 */
@RestController
@RequestMapping("/product/ledger")
@Validated
public class ProductLedgerController {

    /** 所属页面菜单编码：产品台账 */
    private static final String LEDGER_PAGE = "PRODUCT_LEDGER";

    /** 所属页面菜单编码：新建产品 */
    private static final String CREATE_PAGE = "PRODUCT_CREATE_NEW";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    /** 导出文件名 */
    private static final String EXPORT_FILE_NAME = "product-ledger.csv";

    private final ProductService productService;

    public ProductLedgerController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 新增产品草稿。
     */
    @Permission(code = "PRODUCT_DECLARE_CREATE", name = "产品申报新增",
            type = PermissionType.CREATE, page = CREATE_PAGE)
    @PostMapping("/draft")
    public Result<Long> createDraft(@Valid @RequestBody ProductSaveDTO dto,
                                    @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                    String idempotentKey) {
        return Result.ok(productService.createDraft(dto, idempotentKey));
    }

    /**
     * 保存草稿：仅草稿状态可修改，产品代码可改。
     */
    @Permission(code = "PRODUCT_DECLARE_UPDATE", name = "产品申报修改",
            type = PermissionType.UPDATE, page = CREATE_PAGE)
    @PutMapping("/{productId}/draft")
    public Result<Void> updateDraft(@PathVariable("productId") Long productId,
                                    @Valid @RequestBody ProductSaveDTO dto,
                                    @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                    String idempotentKey) {
        productService.updateDraft(productId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 删除草稿：产品代码不释放。
     */
    @Permission(code = "PRODUCT_DECLARE_DELETE", name = "产品申报删除",
            type = PermissionType.DELETE, page = CREATE_PAGE)
    @DeleteMapping("/{productId}")
    public Result<Void> deleteDraft(@PathVariable("productId") Long productId,
                                    @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                    String idempotentKey) {
        productService.deleteDraft(productId, idempotentKey);
        return Result.ok();
    }

    /**
     * 提交申报审批：必填校验、生成审批单文件并启动审批流。
     */
    @Permission(code = "PRODUCT_DECLARE_SUBMIT", name = "产品申报提交审批",
            type = PermissionType.TRADE, page = CREATE_PAGE)
    @PostMapping("/{productId}/submit")
    public Result<ProductSubmitResultVO> submit(@PathVariable("productId") Long productId,
                                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                                String idempotentKey) {
        return Result.ok(productService.submit(productId, idempotentKey));
    }

    /**
     * 台账手动提交：待审批且模板可用时重新发起审批。
     */
    @Permission(code = "PRODUCT_LEDGER_SUBMIT", name = "产品台账提交审批",
            type = PermissionType.TRADE, page = LEDGER_PAGE)
    @PostMapping("/{productId}/manual-submit")
    public Result<ProductSubmitResultVO> manualSubmit(@PathVariable("productId") Long productId,
                                                      @RequestHeader(value = IDEMPOTENT_KEY_HEADER,
                                                              required = false) String idempotentKey) {
        return Result.ok(productService.manualSubmit(productId, idempotentKey));
    }

    /**
     * 产品详情：基本信息、申报表单分组字段与可售渠道。
     */
    @Permission(code = "PRODUCT_LEDGER_DETAIL", name = "产品台账详情查询",
            type = PermissionType.QUERY, page = LEDGER_PAGE)
    @GetMapping("/{productId}")
    public Result<ProductDetailVO> detail(@PathVariable("productId") Long productId) {
        return Result.ok(productService.detail(productId));
    }

    /**
     * 产品台账分页查询。
     */
    @Permission(code = "PRODUCT_LEDGER_LIST", name = "产品台账列表查询",
            type = PermissionType.QUERY, page = LEDGER_PAGE)
    @GetMapping
    public Result<Page<ProductVO>> page(@Valid ProductQueryDTO query) {
        return Result.ok(productService.page(query));
    }

    /**
     * 产品台账导出：按当前查询条件导出 CSV。
     */
    @Permission(code = "PRODUCT_LEDGER_EXPORT", name = "产品台账导出",
            type = PermissionType.OTHER, page = LEDGER_PAGE)
    @GetMapping("/export")
    public void export(@Valid ProductQueryDTO query, HttpServletResponse response) throws IOException {
        List<ProductVO> records = productService.export(query);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + EXPORT_FILE_NAME + "\"");
        PrintWriter writer = response.getWriter();
        // UTF-8 BOM，便于 Excel 正确识别中文
        writer.write('\uFEFF');
        writer.println("产品代码,产品名称,产品类型,所属目录,币种,产品状态,起存金额,执行利率,存期,期限单位,"
                + "发行起始日,发行结束日,申报提交时间,创建人,创建时间");
        for (ProductVO vo : records) {
            writer.println(String.join(",",
                    csv(vo.getProdCode()), csv(vo.getProdName()), csv(vo.getProdTypeName()),
                    csv(vo.getCatalogName()), csv(vo.getCurrency()), csv(vo.getProdStatus()),
                    csv(vo.getMinAmount()), csv(vo.getExecRate()), csv(vo.getTermValue()),
                    csv(vo.getTermUnit()), csv(vo.getSaleStartDate()), csv(vo.getSaleEndDate()),
                    csv(vo.getDeclareSubmitTime()), csv(vo.getCreateBy()), csv(vo.getCreateTime())));
        }
        writer.flush();
    }

    /**
     * CSV 单元格转义：含分隔符、引号或换行时加引号并转义内部引号。
     */
    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
