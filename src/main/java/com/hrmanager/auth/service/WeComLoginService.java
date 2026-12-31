package com.hrmanager.auth.service;

import com.hrmanager.auth.dto.LoginResult;
import com.hrmanager.common.FeatureProperties;
import com.hrmanager.common.BusinessException;
import com.hrmanager.integration.wecom.WeComClient;
import com.hrmanager.integration.wecom.WeComException;
import com.hrmanager.integration.wecom.WeComProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 企业微信小程序自动登录: 企微 code 换 UserID, 再按 UserID 找员工. */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeComLoginService {

    private final WeComClient weComClient;
    private final WeComProperties properties;
    private final FeatureProperties features;
    private final AuthService authService;

    /** @param oauth true 是企微网页授权 (H5) 的 code, false 是小程序 wx.qy.login 的 code */
    public LoginResult login(String code, boolean oauth) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException("缺少企业微信登录 code");
        }
        String userId;
        try {
            userId = oauth ? weComClient.userIdOfOAuthCode(code) : weComClient.userIdOfLoginCode(code);
        } catch (WeComException ex) {
            log.warn("wecom code2session failed: {}", ex.getMessage());
            throw new BusinessException("企业微信登录失败，请重新打开小程序");
        }
        return authService.loginByWecomUser(userId, properties.isUseEmployeeNoFallback());
    }

    /** H5 入口: 企微已启用时返回授权跳转地址, 否则返回 null. */
    public String oauthUrl(String redirectUri) {
        return properties.isReady(features.isWecomEnabled()) ? weComClient.oauthUrl(redirectUri) : null;
    }

    /** 外网 H5 工号密码登录开关, 默认关闭. */
    public boolean isExternalPasswordLoginEnabled() {
        return features.isExternalPasswordLoginEnabled();
    }
}
