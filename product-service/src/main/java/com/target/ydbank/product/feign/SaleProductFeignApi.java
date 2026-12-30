package com.target.ydbank.product.feign;

import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.contract.dto.SaleProductDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 产品中心提供给其他服务的可售产品只读契约（服务间内部接口）。
 * <p>
 * 依据《产品中心》11.9、《服务架构》4.3：其他服务消费产品要素只经本契约，禁止跨服务直连数据库；
 * 内部接口统一挂载 /product/internal 前缀，禁止经网关对外开放。
 */
@RequestMapping("/product/internal/sale")
public interface SaleProductFeignApi {

    /**
     * 按渠道与机构查询已上架可售产品要素。
     */
    @GetMapping
    Result<List<SaleProductDTO>> listSaleProducts(
            @RequestParam(value = "channelCode", required = false) String channelCode,
            @RequestParam(value = "orgCode", required = false) String orgCode);

    /**
     * 按产品 ID 查询已上架可售产品要素，未上架返回 40053。
     */
    @GetMapping("/{productId}")
    Result<SaleProductDTO> getSaleProduct(@PathVariable("productId") Long productId);
}
