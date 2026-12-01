package com.hrmanager.integration.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {

    /** local 或 s3. */
    private String type = "local";

    private String localDir = "data/files";

    private S3 s3 = new S3();

    @Data
    public static class S3 {
        private String endpoint;
        private String region = "us-east-1";
        private String bucket = "hr-files";
        private String accessKey;
        private String secretKey;
    }
}
