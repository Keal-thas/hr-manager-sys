package com.hrmanager.integration.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/** S3 协议对象存储的连接参数. */
@Data
@ConfigurationProperties(prefix = "hrms.storage")
public class StorageProperties {

    private String endpoint;
    private String region = "us-east-1";
    private String bucket = "hr-files";
    private String accessKey;
    private String secretKey;
    /** 各类别文件的保留天数, 未配置的类别不过期. 清理任务按 file_object.expires_at 执行. */
    private Map<String, Integer> retentionDays = new HashMap<>();
}
