package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.SaleProductDTO;
import com.target.ydbank.product.feign.SaleProductFeignApi;
import com.target.ydbank.product.service.SaleProductService;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 可售产品只读契约实现（服务间内部接口，挂载 /product/internal 前缀，禁止经网关对外开放）。
 * <p>
 * 依据《产品中心》11.9：跨服务消费产品要素只经本契约（R-036）。
 */
@RestController
public class ProductSaleInternalController implements SaleProductFeignApi {

    private final SaleProductService saleProductService;

    public ProductSaleInternalController(SaleProductService saleProductService) {
        this.saleProductService = saleProductService;
    }

    @Override
    public Result<List<SaleProductDTO>> listSaleProducts(String channelCode, String orgCode) {
        return Result.ok(saleProductService.listForInternal(channelCode, orgCode));
    }

    @Override
    public Result<SaleProductDTO> getSaleProduct(Long productId) {
        return Result.ok(saleProductService.getForInternal(productId));
    }
}
