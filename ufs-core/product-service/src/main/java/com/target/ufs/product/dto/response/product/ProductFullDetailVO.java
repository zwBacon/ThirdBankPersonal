package com.target.ufs.product.dto.response.product;

import com.target.ufs.product.dto.response.param.ProductParamVO;
import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import com.target.ufs.product.entity.fee.AurumProductFeeCap;
import com.target.ufs.product.entity.fee.AurumProductFeeItem;
import com.target.ufs.product.entity.fee.AurumProductFeeWaiver;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.entity.rate.AurumProductRateConfig;
import com.target.ufs.product.entity.rate.AurumProductRateStrategy;
import com.target.ufs.product.entity.rate.AurumProductRateTier;
import com.target.ufs.product.entity.shelf.AurumProductShelfLog;
import com.target.ufs.product.entity.version.AurumProductVersion;
import lombok.Data;

import java.util.List;

/**
 * 产品完整详情（v2.0.0 扩 9 段，API_CONTRACT v1.0.3 §5 / PRODUCT_BACKEND v2.0.1 §7.4）。
 *
 * <p><b>9 段结构</b>：</p>
 * <ol>
 *   <li>{@link #basic} —— 主表基础信息</li>
 *   <li>{@link #biz} —— 业务特性集</li>
 *   <li>{@link #issuer} —— 机构特性集</li>
 *   <li>{@link #compliance} —— 合规特性集</li>
 *   <li>{@link #deposit} —— 存款特性集</li>
 *   <li>{@link #params} —— 产品参数</li>
 *   <li>{@link #pricing} —— 定价与费率（平铺）</li>
 *   <li>{@link #issueAndShelf} —— 发行与上下架</li>
 *   <li>{@link #lifecycle} + {@link #versions} —— 生命周期 + 版本</li>
 * </ol>
 *
 * <p><b>注</b>：营销字段（{@code summary} / {@code detailText} / {@code heroImageUrl} / {@code isHot} /
 * {@code isRecommended}）通过 {@code basic} 访问，<b>不</b>单独加 {@code marketing} 段（P1-9 裁决）。</p>
 */
@Data
public class ProductFullDetailVO {

    /** Tab1 基础信息 */
    private ProductBasicVO basic;

    /** v2.0.0 新增：Tab2 业务特性集 */
    private AurumProductFeatureBiz biz;

    /** v2.0.0 新增：Tab3 机构特性集 */
    private AurumProductFeatureIssuer issuer;

    /** v2.0.0 新增：Tab4 合规特性集 */
    private AurumProductFeatureCompliance compliance;

    /** v2.0.0 新增：Tab5 存款特性集 */
    private AurumProductFeatureDeposit deposit;

    /** Tab6 参数 */
    private ProductParamVO params;

    /** Tab7 定价与费率（平铺） */
    private PricingVO pricing;

    /** Tab8 发行与上下架 */
    private IssueAndShelfVO issueAndShelf;

    /** v2.0.0 新增：Tab9 生命周期 */
    private List<AurumProductLifecycle> lifecycle;

    /** v2.0.0 新增：Tab9 版本 */
    private List<AurumProductVersion> versions;

    @Data
    public static class PricingVO {
        private AurumProductRateConfig rateConfig;
        private List<AurumProductRateTier> tiers;
        private List<AurumProductRateStrategy> strategies;
        private List<AurumProductFeeItem> feeItems;
        private List<AurumProductFeeWaiver> feeWaivers;
        private AurumProductFeeCap feeCap;
    }

    @Data
    public static class IssueAndShelfVO {
        private List<AurumProductIssue> issues;
        private List<AurumProductShelfLog> shelfLogs;
    }
}
