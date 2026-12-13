package com.hrmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class HrManagerApplication {

    static {
        // 业务时间一律按北京时间, 不随服务器或容器的系统时区变化; 要和数据库会话时区 (+08:00) 一致.
        // 写在静态块里, 让 @SpringBootTest 不经过 main 也生效.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    }

    public static void main(String[] args) {
        SpringApplication.run(HrManagerApplication.class, args);
    }
}
