package com.target.ydbank.config.platform.file.config;

import io.minio.MinioClient;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 客户端配置：文件统一存储于对象存储，禁止落服务本地磁盘（R-031）。
 * <p>
 * 连接信息由 Nacos 下发，代码库只保留本地默认值；存储桶按 plt_param 的
 * {@code file.storage.bucket} 按模块读取，不在配置中固化。
 */
@Configuration
public class MinioConfig {

    @Bean
    @ConfigurationProperties(prefix = "ydbank.minio")
    public MinioProperties minioProperties() {
        return new MinioProperties();
    }

    @Bean
    public MinioClient minioClient(MinioProperties properties) {
        return MinioClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();
    }

    /**
     * MinIO 连接参数。
     */
    @Data
    public static class MinioProperties {

        /** 服务端访问地址 */
        private String endpoint;

        /** 访问密钥 */
        private String accessKey;

        /** 密钥 */
        private String secretKey;

        /** 预签名地址对外域名，为空时使用 endpoint */
        private String publicEndpoint;

        /** 预签名有效期（秒） */
        private int presignedExpirySeconds = 600;
    }
}
