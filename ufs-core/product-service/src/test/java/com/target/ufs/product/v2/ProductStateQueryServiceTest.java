package com.target.ufs.product.v2;

import com.target.ufs.product.dto.v2.response.ProductStateResp;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.config.AttachmentRuleConfigMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaFreezeRecordMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.v2.ProductStateQueryService;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * T02：六组状态 + allowedActions；额度控制关闭时金额归零。
 */
@ExtendWith(MockitoExtension.class)
class ProductStateQueryServiceTest {

    @Mock
    private AurumProductMapper productMapper;
    @Mock
    private AurumApprovalInstanceMapper approvalInstanceMapper;
    @Mock
    private AurumProductParamVersionMapper paramVersionMapper;
    @Mock
    private AurumProductChannelPublishMapper channelPublishMapper;
    @Mock
    private AurumProductIssueMapper issueMapper;
    @Mock
    private AurumProductQuotaMapper quotaMapper;
    @Mock
    private AurumProductQuotaFreezeRecordMapper freezeRecordMapper;
    @Mock
    private AurumSaleFileMapper saleFileMapper;
    @Mock
    private AurumProductChangeMapper changeMapper;
    @Mock
    private AttachmentRuleConfigMapper attachmentRuleConfigMapper;

    private ProductStateQueryService service;

    @BeforeEach
    void setUp() {
        service = new ProductStateQueryService(productMapper, approvalInstanceMapper,
                paramVersionMapper, channelPublishMapper, issueMapper, quotaMapper,
                freezeRecordMapper, saleFileMapper, changeMapper, attachmentRuleConfigMapper,
                new GuardEvaluator());
    }

    @Test
    void get_quotaControlOff_zeroesAmounts_andExposes22Actions() {
        AurumProduct p = new AurumProduct();
        p.setId(1L);
        p.setProductCode("PRD001");
        p.setProductName("测试产品");
        p.setLifecycleStage("ON_SALE");
        p.setSalesStatus("ON_SALE");
        p.setGlobalListingStatus("LISTED");
        p.setVersion(7);
        when(productMapper.selectOne(any())).thenReturn(p);

        when(issueMapper.selectList(any())).thenReturn(List.of());

        AurumProductQuota q = new AurumProductQuota();
        q.setId(10L);
        q.setProductId("PRD001");
        q.setQuotaControl("FALSE");
        q.setTotalAmount("1000.00");
        q.setAvailableAmount("500.00");
        when(quotaMapper.selectOne(any())).thenReturn(q);
        when(quotaMapper.selectList(any())).thenReturn(List.of());

        when(changeMapper.selectCount(any())).thenReturn(0L);
        when(attachmentRuleConfigMapper.selectCount(any())).thenReturn(0L);

        ProductStateResp resp = service.get("PRD001", true, false, true);

        assertThat(resp.getProductId()).isEqualTo("PRD001");
        assertThat(resp.getLifecycleStage()).isEqualTo("ISSUED");
        assertThat(resp.getVersion()).isEqualTo(7);
        assertThat(resp.getAllowedActions()).hasSize(22);
        assertThat(resp.getActionsVersion()).isEqualTo(7);
        assertThat(resp.getQuotaSummary().isControl()).isFalse();
        assertThat(resp.getQuotaSummary().getTotalAmount()).isEqualTo("0.00");
        assertThat(resp.getQuotaSummary().getAvailableAmount()).isEqualTo("0.00");
        assertThat(resp.getQuotaSummary().getUnit()).isEqualTo("元");
        assertThat(resp.getIssueSummary().getTotal()).isZero();
        assertThat(resp.getAttachmentSummary().getStatus()).isEqualTo("NOT_STARTED");

        ProductStateResp.AllowedAction list = resp.getAllowedActions().stream()
                .filter(a -> "list".equals(a.getCode())).findFirst().orElseThrow();
        assertThat(list.isEnabled()).isFalse();
        assertThat(list.getReasonCode())
                .isIn("GUARD_PARAM_NOT_PUBLISHED", "GUARD_NO_DISPLAYABLE_ISSUE");
    }
}
