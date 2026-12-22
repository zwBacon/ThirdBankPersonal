package com.target.ufs.product.service.audit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.response.audit.AuditTypeCountVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;

/**
 * 审计日志 Service（v2.0.0 扩展）。
 *
 * <p>v2.0.0 新增 3 个显式追加方法（PRODUCT_BACKEND v2.0.1 §11.7 / §11.8）：
 * Service 内显式记录比依赖 Controller 切面（{@code AuditLogAspect}）更可靠——
 * 后者在非 HTTP 场景（如定时任务、内部事务）不触发。</p>
 */
public interface AuditLogService {

    /** 原样保存（{@code AuditLogAspect} 使用） */
    void save(AurumAuditLog auditLog);

    /** 文档 3.27.1 完整筛选 */
    Page<AurumAuditLog> page(Integer pageNum, Integer pageSize,
                             String bizType, String httpMethod, String operationType,
                             String operatorId, String resultFlag, String keyword,
                             String createdAtStart, String createdAtEnd);

    /** 文档 3.27.2 详情 */
    AurumAuditLog detail(Long id);

    /** 文档 3.27.3 类型计数 */
    AuditTypeCountVO typeCount(String bizType, String httpMethod, String operatorId,
                               String resultFlag, String createdAtStart, String createdAtEnd);

    // ==================== v2.0.0 新增：显式追加 ====================

    /** 追加 CREATE 类型审计（创建产品 / 复制产品用） */
    void appendCreate(String bizType, String bizId,
                      String operatorId, String now, String description);

    /** 追加 UPDATE 类型审计（更新产品用） */
    void appendUpdate(String bizType, String bizId,
                      String operatorId, String now, String description);

    /** 追加 DELETE 类型审计（删除产品用） */
    void appendDelete(String bizType, String bizId,
                      String operatorId, String now, String description);
}
