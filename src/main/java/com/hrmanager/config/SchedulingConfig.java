package com.hrmanager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 开启定时任务. 每个实例都会执行, 任务本身必须能多实例并行. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
