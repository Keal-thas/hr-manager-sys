package com.hrmanager.integration.storage;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfig {

    @Bean
    public FileStorage fileStorage(StorageProperties properties) {
        String type = properties.getType();
        if ("s3".equalsIgnoreCase(type)) {
            return new S3FileStorage(properties.getS3());
        }
        if ("local".equalsIgnoreCase(type)) {
            return new LocalFileStorage(properties.getLocalDir());
        }
        throw new IllegalStateException("app.storage.type 只支持 local 或 s3: " + type);
    }
}
