package com.target.ufs.product.dto.request.channel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 批量发布/取消发布请求（v2.3.0 新增，{@code POST /channels/publish/batch}）。
 *
 * <p><b>用途</b>：渠道管理主从布局右侧面板，"全选/清空"分组渠道时调用。</p>
 * <p><b>上限</b>：{@code channelCodes} 单次 ≤ 200（D4 裁决）；超限 {@code P10006}。</p>
 */
@Data
public class ChannelBatchPublishReq {

    /** 产品 ID */
    @NotBlank(message = "产品ID不能为空")
    private String productId;

    /** 渠道编码列表（单次 ≤ 200） */
    @NotEmpty(message = "渠道列表不能为空")
    private List<String> channelCodes;

    /** 'TRUE' / 'FALSE' */
    @NotBlank(message = "发布标志不能为空")
    @Pattern(regexp = "TRUE|FALSE", message = "发布标志只能为 TRUE 或 FALSE")
    private String publishFlag;

    /** 展示标签（可选，null 时保留原值；非 null 时覆盖） */
    @Size(max = 100, message = "展示标签不能超过 100 字")
    private String displayTag;

    /** 'TRUE' / 'FALSE'（可选，null 时保留原值） */
    @Pattern(regexp = "TRUE|FALSE", message = "置顶标志只能为 TRUE 或 FALSE")
    private String pinnedFlag;
}
