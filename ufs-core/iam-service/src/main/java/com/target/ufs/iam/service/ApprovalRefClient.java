package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.mapper.OrgMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalRefClient {

    private final ObjectMapper objectMapper;

    @Value("${ufs.approval.product-base-url:http://localhost:9000}")
    private String productBaseUrl;

    public long countNodeRefs(String targetType, Long targetId) {
        if (targetId == null) return 0L;
        String url = productBaseUrl + "/approval-flows/node-refs?targetType=" + targetType + "&targetId=" + targetId;
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return 0L;
            JsonNode body = objectMapper.readTree(response.body());
            JsonNode data = body.path("data");
            return data.isNumber() ? data.asLong() : 0L;
        } catch (Exception e) {
            log.warn("审批流引用校验失败：{}", url);
            return 0L;
        }
    }

    public void assertNoActiveRefs(String targetType, Long targetId, String label) {
        long count = countNodeRefs(targetType, targetId);
        if (count > 0) {
            throw new BizException(CfgErrorCode.RULE,
                    label + "已被 " + count + " 个启用中的审批流节点引用，请先调整审批流配置");
        }
    }
}
