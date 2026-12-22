package com.target.ufs.product.v2;

import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.service.v2.LifecycleEventQueryService;
import com.target.ufs.product.service.v2.ProductIssueQueryService;
import com.target.ufs.product.service.v2.ProductTemplateFieldService;
import com.target.ufs.product.service.v2.SaleFileQueryService;
import com.target.ufs.product.service.v2.StateBatchService;
import com.target.ufs.product.service.v2.WizardStateService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 第 2 轮只读接口的纯逻辑单测（无 DB、无 Spring 上下文）。
 */
class Round2QueryLogicTest {

    // ==================== T06 期次 ====================

    @Test
    void saleModeFollowsIssueStatus() {
        assertEquals("RESERVATION", ProductIssueQueryService.saleModeOf("RAISING"));
        assertEquals("PURCHASABLE", ProductIssueQueryService.saleModeOf("ESTABLISHED"));
        assertEquals("PURCHASABLE", ProductIssueQueryService.saleModeOf("IN_FORCE"));
        assertNull(ProductIssueQueryService.saleModeOf("FAILED"));
        assertNull(ProductIssueQueryService.saleModeOf("TERMINATED"));
    }

    // ==================== T07 1+9 ====================

    @Test
    void genStatusMapsToDictionaryCodes() {
        assertEquals("NOT_STARTED", SaleFileQueryService.genStatusOf(null));
        assertEquals("GENERATED", SaleFileQueryService.genStatusOf("GENERATED"));
        assertEquals("GENERATED", SaleFileQueryService.genStatusOf("GENERATED_REVIEWED"));
        assertEquals("UPLOADED", SaleFileQueryService.genStatusOf("UPLOADED"));
        assertEquals("NOT_STARTED", SaleFileQueryService.genStatusOf("UNKNOWN"));
    }

    @Test
    void seqKeepsSpecThenAttachments() {
        assertEquals(1, SaleFileQueryService.seqOf("DOC_SPEC"));
        assertEquals(2, SaleFileQueryService.seqOf("ATTACH_01"));
        assertEquals(10, SaleFileQueryService.seqOf("ATTACH_09"));
    }

    @Test
    void summaryAggregatesVerifyStatus() {
        assertEquals("NOT_STARTED", SaleFileQueryService.summarize(List.of()).getStatus());

        assertEquals("FAILED", SaleFileQueryService.summarize(List.of(item("PASSED"), item("FAILED"))).getStatus());

        SaleFileListResp.Summary passed = SaleFileQueryService.summarize(
                List.of(item("PASSED"), item("WAIVED")));
        assertEquals("PASSED", passed.getStatus());
        assertEquals(2, passed.getTotal());

        assertEquals("PARTIAL", SaleFileQueryService.summarize(
                List.of(item("PASSED"), item("PENDING"))).getStatus());
    }

    private SaleFileListResp.Item item(String verifyStatus) {
        SaleFileListResp.Item item = new SaleFileListResp.Item();
        item.setVerifyStatus(verifyStatus);
        return item;
    }

    // ==================== T04 模板属性 ====================

    @Test
    void templateFieldSummaryAddsUp() {
        assertEquals(56, ProductTemplateFieldService.summaryOf(52, 4).getTotal());
        assertEquals(54, ProductTemplateFieldService.summaryOf(50, 4).getTotal());
    }

    // ==================== T10 向导 ====================

    @Test
    void wizardStepStatus() {
        assertEquals("NOT_STARTED", WizardStateService.statusOf(0, false));
        assertEquals("COMPLETED", WizardStateService.statusOf(0, true));
        assertEquals("IN_PROGRESS", WizardStateService.statusOf(2, true));
    }

    // ==================== T11 批量 ====================

    @Test
    void batchLimitIs200() {
        List<String> twoHundred = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            twoHundred.add("P" + i);
        }
        assertFalse(StateBatchService.exceedsLimit(twoHundred));
        twoHundred.add("P200");
        assertTrue(StateBatchService.exceedsLimit(twoHundred));
        assertEquals("4013", ErrorCodeEnum.BATCH_SIZE_EXCEED.getCode());
    }

    // ==================== T12 生命周期 ====================

    @Test
    void eventLabelPrefersDictionary() {
        assertEquals("期次成立", LifecycleEventQueryService.eventLabel("ISSUE_ESTABLISHED", Map.of()));
        assertEquals("已成立", LifecycleEventQueryService.eventLabel("ISSUE_ESTABLISHED",
                Map.of("ISSUE_ESTABLISHED", "已成立")));
        assertEquals("UNKNOWN_CODE", LifecycleEventQueryService.eventLabel("UNKNOWN_CODE", Map.of()));
    }
}
