package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.SaleProductDTO;
import com.target.ydbank.product.dto.SaleProductQueryDTO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductChannel;
import com.target.ydbank.product.entity.PrdProductSaleOrg;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.PublishStatus;
import com.target.ydbank.product.enums.ShelfStatus;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductSaleOrgMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 可售产品视图单元测试：仅已上架产品、渠道与机构过滤、对外只读契约。
 */
@ExtendWith(MockitoExtension.class)
class SaleProductServiceImplTest {

    private static final Long PRODUCT_ID = 9001L;

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductChannelMapper prdProductChannelMapper;

    @Mock
    private PrdProductSaleOrgMapper prdProductSaleOrgMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    private SaleProductServiceImpl saleProductService;

    private SaleProductServiceImpl service() {
        if (saleProductService == null) {
            saleProductService = new SaleProductServiceImpl(prdProductMapper, prdProductChannelMapper,
                    prdProductSaleOrgMapper, prdTypeMapper);
        }
        return saleProductService;
    }

    @Test
    @DisplayName("渠道无已发布产品时直接返回空结果，不查询产品表")
    void pageEmptyWhenChannelHasNoProduct() {
        when(prdProductChannelMapper.selectProductIdsByChannel("MOBILE")).thenReturn(List.of());
        SaleProductQueryDTO query = new SaleProductQueryDTO();
        query.setChannelCode("MOBILE");

        Page<?> page = service().page(query);

        assertEquals(0, page.getTotal());
        verify(prdProductMapper, never()).selectPage(any(), any());
    }

    @Test
    @DisplayName("可售产品分页返回产品要素与已发布渠道")
    void pageReturnsSaleProduct() {
        SaleProductQueryDTO query = new SaleProductQueryDTO();
        Page<PrdProduct> page = new Page<>(1, 20);
        page.setRecords(List.of(product()));
        page.setTotal(1);
        when(prdProductMapper.selectPage(any(), any())).thenReturn(page);
        when(prdTypeMapper.selectBatchIds(any())).thenReturn(List.of(type()));
        when(prdProductChannelMapper.selectByProducts(any())).thenReturn(List.of(
                channel("MOBILE", PublishStatus.PUBLISHED.name()),
                channel("COUNTER", PublishStatus.OFFLINE.name())));
        when(prdProductSaleOrgMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(org()));

        Page<com.target.ydbank.product.dto.SaleProductVO> result = service().page(query);

        assertEquals(1, result.getTotal());
        assertEquals(List.of("MOBILE"), result.getRecords().get(0).getChannelCodes());
        assertEquals(List.of("ORG001"), result.getRecords().get(0).getOrgCodes());
        assertEquals("定期存款", result.getRecords().get(0).getProdTypeName());
    }

    @Test
    @DisplayName("未上架产品详情返回不可售 40053")
    void detailRejectedWhenNotOnShelf() {
        PrdProduct product = product();
        product.setShelfStatus(ShelfStatus.OFF_SHELF.name());
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product);

        BizException ex = assertThrows(BizException.class, () -> service().detail(PRODUCT_ID));

        assertEquals(ErrorCode.PRODUCT_SALE_UNAVAILABLE, ex.getErrorCode());
    }

    @Test
    @DisplayName("对外只读契约按产品 ID 返回已上架要素")
    void internalContractReturnsSaleProduct() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        lenient().when(prdProductChannelMapper.selectByProducts(any())).thenReturn(List.of(
                channel("MOBILE", PublishStatus.PUBLISHED.name())));

        SaleProductDTO dto = service().getForInternal(PRODUCT_ID);

        assertEquals(PRODUCT_ID, dto.getProductId());
        assertEquals("P9001", dto.getProdCode());
        assertEquals(new BigDecimal("2.10000000"), dto.getExecRate());
        assertEquals(List.of("MOBILE"), dto.getChannelCodes());
    }

    @Test
    @DisplayName("对外只读契约查询未上架产品返回不可售")
    void internalContractRejectedWhenNotOnShelf() {
        PrdProduct product = product();
        product.setProdStatus(ProductStatus.OFF_SHELF.name());
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product);

        BizException ex = assertThrows(BizException.class, () -> service().getForInternal(PRODUCT_ID));

        assertEquals(ErrorCode.PRODUCT_SALE_UNAVAILABLE, ex.getErrorCode());
    }

    private PrdProduct product() {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P9001");
        product.setProdName("稳赢一号");
        product.setProdTypeId(7101L);
        product.setProdTypeCode("DEP_REGULAR");
        product.setCurrency("CNY");
        product.setProdStatus(ProductStatus.ON_SHELF.name());
        product.setShelfStatus(ShelfStatus.ON_SHELF.name());
        product.setMinAmount(new BigDecimal("10000.00"));
        product.setExecRate(new BigDecimal("2.10000000"));
        product.setTermValue(12);
        product.setTermUnit("MONTH");
        return product;
    }

    private PrdType type() {
        PrdType type = new PrdType();
        type.setId(7101L);
        type.setProdTypeCode("DEP_REGULAR");
        type.setProdTypeName("定期存款");
        return type;
    }

    private PrdProductChannel channel(String code, String publishStatus) {
        PrdProductChannel channel = new PrdProductChannel();
        channel.setProductId(PRODUCT_ID);
        channel.setChannelCode(code);
        channel.setPublishStatus(publishStatus);
        return channel;
    }

    private PrdProductSaleOrg org() {
        PrdProductSaleOrg org = new PrdProductSaleOrg();
        org.setProductId(PRODUCT_ID);
        org.setOrgCode("ORG001");
        org.setOrgName("总行营业部");
        return org;
    }
}
