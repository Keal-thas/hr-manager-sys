package com.hrmanager.common;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 业务功能开关. 所有面向业务行为的开关集中在这里, 配置统一放在 hrms.feature;
 * 开发/测试种子数据开关仍在 hrms.seed.
 */
@Data
@Component
@ConfigurationProperties(prefix = "hrms.feature")
public class FeatureProperties {

    /** 企业微信应用消息推送总开关. */
    private boolean wecomEnabled;

    /** 外网 H5 是否允许工号密码登录. */
    private boolean externalPasswordLoginEnabled;

    /** 员工端我的考勤是否允许选择年月查询; 默认只看当月. */
    private boolean attendanceMonthSelectable;
}
