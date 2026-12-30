package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.product.dto.ProductDetailVO;
import com.target.ydbank.product.dto.ProductQueryDTO;
import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.dto.ProductVO;

import java.util.List;

/**
 * 产品台账与申报服务。
 * <p>
 * 依据《产品中心》11.3、11.4 与《附录 B.1》《附录 C》：台账多条件查询与数据范围过滤、
 * 草稿保存与续写、提交申报审批、审批结果回写、导出与可执行动作计算；
 * 产品代码草稿态可改、提交后锁定、删除不释放（R-023），创建时快照字段定义版本（R-024），
 * 写操作携带幂等键（R-035），状态流转使用条件更新（R-034）。
 */
public interface ProductService {

    /**
     * 新增产品草稿，快照字段定义版本。
     */
    Long createDraft(ProductSaveDTO dto, String idempotentKey);

    /**
     * 保存草稿，仅草稿状态可修改。
     */
    void updateDraft(Long productId, ProductSaveDTO dto, String idempotentKey);

    /**
     * 删除草稿，产品代码不释放。
     */
    void deleteDraft(Long productId, String idempotentKey);

    /**
     * 提交申报审批：必填校验、生成审批单文件、启动审批流。
     */
    ProductSubmitResultVO submit(Long productId, String idempotentKey);

    /**
     * 台账手动提交：待审批且模板可用时重新发起。
     */
    ProductSubmitResultVO manualSubmit(Long productId, String idempotentKey);

    /**
     * 台账分页查询，按角色数据范围过滤并计算可执行动作。
     */
    Page<ProductVO> page(ProductQueryDTO query);

    /**
     * 台账导出：按查询条件返回全量结果，由接口层写出文件。
     */
    List<ProductVO> export(ProductQueryDTO query);

    /**
     * 产品详情：基本信息、申报表单分组字段与可售渠道。
     */
    ProductDetailVO detail(Long productId);
}
