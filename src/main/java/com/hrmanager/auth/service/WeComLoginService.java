package com.hrmanager.auth.service;

import com.hrmanager.auth.dto.LoginResult;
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
    private final AuthService authService;

    public LoginResult login(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException("缺少企业微信登录 code");
        }
        String userId;
        try {
            userId = weComClient.userIdOfLoginCode(code);
        } catch (WeComException ex) {
            log.warn("wecom code2session failed: {}", ex.getMessage());
            throw new BusinessException("企业微信登录失败，请重新打开小程序");
        }
        return authService.loginByWecomUser(userId, properties.isUseEmployeeNoFallback());
    }
}
