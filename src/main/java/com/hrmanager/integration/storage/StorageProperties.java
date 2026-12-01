package com.hrmanager.integration.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** S3 协议对象存储的连接参数. */
@Data
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    private String endpoint;
    private String region = "us-east-1";
    private String bucket = "hr-files";
    private String accessKey;
    private String secretKey;
}
