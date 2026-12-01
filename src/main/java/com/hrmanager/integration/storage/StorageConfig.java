package com.hrmanager.integration.storage;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfig {

    @Bean
    public FileStorage fileStorage(StorageProperties properties) {
        String type = properties.getType();
        if ("s3".equalsIgnoreCase(type)) {
            StorageProperties.S3 s3 = properties.getS3();
            if (!StringUtils.hasText(s3.getAccessKey()) || !StringUtils.hasText(s3.getSecretKey())) {
                throw new IllegalStateException(
                        "缺少对象存储密钥: 设置 S3_ACCESS_KEY 和 S3_SECRET_KEY, 本地开发见 README 的快速启动");
            }
            return new S3FileStorage(s3);
        }
        if ("local".equalsIgnoreCase(type)) {
            return new LocalFileStorage(properties.getLocalDir());
        }
        throw new IllegalStateException("app.storage.type 只支持 local 或 s3: " + type);
    }
}
