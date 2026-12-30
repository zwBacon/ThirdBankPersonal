package com.target.ydbank.product.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 附件生成异步配置：一键生成与续生成以独立线程池执行，接口立即返回批次号（R-028）。
 */
@Configuration
@EnableAsync
public class AttachmentAsyncConfig {

    /**
     * 附件生成线程池。
     */
    @Bean(name = "attachmentGenerateExecutor")
    public TaskExecutor attachmentGenerateExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("product-attachment-");
        executor.initialize();
        return executor;
    }
}
