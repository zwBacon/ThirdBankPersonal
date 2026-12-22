package com.target.ufs.product.controller.product;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.service.product.ProductInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 产品信息补充页接口（M1~M7）。
 *
 * <p>{@code GET /products/{id}/info} 查询补充内容 + 新建页上下文；
 * {@code PUT /products/{id}/info} 保存补充内容（按 Schema 白名单过滤）。</p>
 */
@RestController
@RequestMapping("/products/{id}/info")
@RequiredArgsConstructor
public class ProductInfoController {

    private final ProductInfoService productInfoService;

    @GetMapping
    public Result<Map<String, Object>> get(@PathVariable Long id) {
        return Result.ok(productInfoService.getInfo(id));
    }

    @PutMapping
    public Result<Void> save(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        productInfoService.saveInfo(id, body);
        return Result.ok();
    }
}
