package com.target.ydbank.gateway.service;

import com.target.ydbank.gateway.entity.GwAccessLog;
import com.target.ydbank.gateway.mapper.GwAccessLogMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.concurrent.RejectedExecutionException;

/**
 * 访问日志落库服务：异步写入 ydbank_gateway.gw_access_log，不阻塞网关请求线程。
 */
@Service
public class AccessLogService {

    private static final Logger log = LoggerFactory.getLogger(AccessLogService.class);

    @Resource
    private GwAccessLogMapper gwAccessLogMapper;

    @Resource(name = "gatewayAccessLogExecutor")
    private ThreadPoolTaskExecutor gatewayAccessLogExecutor;

    public void save(GwAccessLog accessLog) {
        try {
            gatewayAccessLogExecutor.execute(() -> {
                try {
                    gwAccessLogMapper.insert(accessLog);
                } catch (Exception ex) {
                    log.error("访问日志写库失败 traceId={}, path={}, accessLog={}",
                            accessLog.getTraceId(), accessLog.getRequestPath(), accessLog , ex);
                }
            });
        } catch (RejectedExecutionException ex) {
            log.warn("访问日志队列已满，丢弃记录 traceId={}, path={}",
                    accessLog.getTraceId(), accessLog.getRequestPath());
        }
    }
}
