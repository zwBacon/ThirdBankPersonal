package com.target.ufs.product.entity.quota;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 额度冻结记录 Entity（v2.1.0 新增）。
 *
 * <p>来源：额度管理·冻结记录改造接口说明 v2.1.0。</p>
 * <p>状态机：FROZEN →（部分处理）→ PARTIAL →（全部处理）→ CLOSED。</p>
 * <p>remaining = freeze_amount - confirmed_amount - released_amount。</p>
 * <p>唯一索引：{@code uk_aurum_quota_freeze_record_biz_no (quota_id, biz_no) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product_quota_freeze_record")
public class AurumProductQuotaFreezeRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 aurum_product_quota.id */
    private String quotaId;

    /** 关联 aurum_product_quota_alloc.id（可选） */
    private String allocId;

    /** 业务单号（occupy 幂等键） */
    private String bizNo;

    /** 冻结金额（occupy 时确定，不变） */
    private String freezeAmount;

    /** 累计确认金额 */
    private String confirmedAmount;

    /** 累计释放金额 */
    private String releasedAmount;

    /** 状态：FROZEN / PARTIAL / CLOSED */
    private String status;

    /** 冻结原因（可能为空） */
    private String reason;

    /** 销售单号（confirm 时可选） */
    private String saleOrderNo;

    /* ==================== v2.2 冻结类型（契约 §2.4 额度动作） ==================== */
    /** 业务类型（字典 BIZ_TYPE） */
    private String bizType;
    /** 操作类型：OCCUPY / RELEASE / CONFIRM */
    private String operateType;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
