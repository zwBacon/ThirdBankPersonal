package com.target.ufs.product.config;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import com.target.ufs.common.core.result.PageResult;
/**
 * 响应体增强：
 * 1) Result<Page<T>> → PageResult<T>（扁平分页，符合前端约定）
 * 2) 其余保持 Result 原样（{code, success, data} / {code, errorMessage}）
 */
@RestControllerAdvice(basePackages = "com.target.ufs.product.controller")
public class PageResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {
        return true;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (body instanceof Result<?> result && result.getData() instanceof Page<?> page) {
            return PageResult.of((Page) page);
        }
        return body;
    }
}
