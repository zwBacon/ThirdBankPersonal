package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 发行信息补充页面数据：产品基本信息、发行分组字段、完整性结果与附件状态。
 */
@Data
public class IssueInfoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    private Long productId;

    /** 产品代码 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 产品类型名称（申报阶段已锁定的只读展示项） */
    private String prodTypeName;

    /** 产品状态 */
    private String prodStatus;

    /** 字段定义版本快照 */
    private Integer fieldVersion;

    /** 发行信息是否补充完整：1-完整 / 0-未完整 */
    private Integer issueCompleteFlag;

    /** 申报基础信息是否已锁定（R-027） */
    private boolean baseInfoLocked;

    /** 发行信息当前是否可编辑（仅申报通过与发行补充中可写） */
    private boolean fillable;

    /** 附件是否已解锁：发行信息完整后方可生成或上传（R-026） */
    private boolean attachmentEnabled;

    /** 未齐备的必需附件名称，空即必需附件已齐备 */
    private List<String> missingRequiredAttachments;

    /** 是否可提交发行审批：发行信息完整且必需附件齐备 */
    private boolean submitEnabled;

    /** 发行分组字段与取值 */
    private List<ProductFieldGroupVO> groups;

    /** 完整性判定结果 */
    private IssueCompletenessVO completeness;

    /** 附件清单与当前可用文件 */
    private List<IssueAttachmentVO> attachments;
}
