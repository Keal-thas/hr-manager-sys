package com.hrmanager.integration.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.common.FeatureProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WeComClient {

    private final RestTemplate weComRestTemplate;
    private final ObjectMapper objectMapper;
    private final WeComProperties properties;
    private final FeatureProperties features;

    private volatile String accessToken;
    private volatile long expiresAt;

    public void sendText(String toUser, String content) {
        if (!isReady()) {
            throw new WeComException("企业微信未启用或未配置");
        }
        if (!StringUtils.hasText(toUser)) {
            throw new WeComException("企业微信 UserID 为空");
        }
        try {
            doSend(toUser, content, token());
        } catch (WeComException ex) {
            if (!ex.isTokenInvalid()) {
                throw ex;
            }
            invalidateToken();
            doSend(toUser, content, token());
        }
    }

    /** 企微小程序登录: 用 wx.qy.login 拿到的 code 换当前打开小程序的成员 UserID. */
    public String userIdOfLoginCode(String code) {
        return userIdOf("/cgi-bin/miniprogram/jscode2session?access_token={token}&js_code={code}&grant_type=authorization_code", code);
    }

    /** 企微网页授权 (H5): 用 OAuth 跳转回来带的 code 换成员 UserID. */
    public String userIdOfOAuthCode(String code) {
        return userIdOf("/cgi-bin/auth/getuserinfo?access_token={token}&code={code}", code);
    }

    private String userIdOf(String path, String code) {
        if (!isReady()) {
            throw new WeComException("企业微信未启用或未配置");
        }
        try {
            return queryUserId(path, code, token());
        } catch (WeComException ex) {
            if (!ex.isTokenInvalid()) {
                throw ex;
            }
            invalidateToken();
            return queryUserId(path, code, token());
        }
    }

    private String queryUserId(String path, String code, String token) {
        JsonNode response = weComRestTemplate.getForObject(properties.getBaseUrl() + path, JsonNode.class, token, code);
        checkResponse(response, "get userid");
        String userId = response.path("userid").asText();
        if (!StringUtils.hasText(userId)) {
            throw new WeComException("企业微信未返回成员 UserID, 可能不是企业成员");
        }
        return userId;
    }

    /** 网页授权入口地址; 授权后企微带着 code 跳回 redirectUri (域名必须是应用的可信域名). */
    public String oauthUrl(String redirectUri) {
        return "https://open.weixin.qq.com/connect/oauth2/authorize?appid=" + properties.getCorpId()
                + "&redirect_uri=" + urlEncode(redirectUri)
                + "&response_type=code&scope=snsapi_base&agentid=" + properties.getAgentId()
                + "#wechat_redirect";
    }

    private static String urlEncode(String value) {
        try {
            return java.net.URLEncoder.encode(value, "UTF-8");
        } catch (java.io.UnsupportedEncodingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void doSend(String toUser, String content, String token) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("touser", toUser);
        body.put("msgtype", "text");
        body.put("agentid", agentId());
        Map<String, String> text = new LinkedHashMap<>();
        text.put("content", properties.truncateContent(content));
        body.put("text", text);
        body.put("safe", 0);

        String url = properties.getBaseUrl() + "/cgi-bin/message/send?access_token={token}";
        JsonNode response = weComRestTemplate.postForObject(url, body, JsonNode.class, token);
        checkResponse(response, "send message");
    }

    private String token() {
        long now = System.currentTimeMillis();
        String cached = accessToken;
        if (StringUtils.hasText(cached) && expiresAt > now) {
            return cached;
        }
        synchronized (this) {
            now = System.currentTimeMillis();
            if (StringUtils.hasText(accessToken) && expiresAt > now) {
                return accessToken;
            }
            String url = properties.getBaseUrl() + "/cgi-bin/gettoken?corpid={corpId}&corpsecret={secret}";
            try {
                ResponseEntity<JsonNode> response = weComRestTemplate.getForEntity(
                        url, JsonNode.class, properties.getCorpId(), properties.getSecret());
                JsonNode body = response.getBody();
                checkResponse(body, "get token");
                String token = body.path("access_token").asText();
                int expiresIn = body.path("expires_in").asInt(7200);
                if (!StringUtils.hasText(token)) {
                    throw new WeComException("企业微信 access_token 为空");
                }
                accessToken = token;
                expiresAt = System.currentTimeMillis() + Math.max(60, expiresIn - 120) * 1000L;
                log.info("wecom access token refreshed, expires in {}s", expiresIn);
                return accessToken;
            } catch (WeComException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new WeComException("获取企业微信 access_token 失败", ex);
            }
        }
    }

    private void checkResponse(JsonNode body, String action) {
        if (body == null) {
            throw new WeComException("企业微信响应为空: " + action);
        }
        int errcode = body.path("errcode").asInt(-1);
        String errmsg = body.path("errmsg").asText("unknown error");
        if (errcode != 0) {
            throw new WeComException(errcode, "企业微信" + action + "失败: " + errmsg);
        }
    }

    private int agentId() {
        try {
            return Integer.parseInt(properties.getAgentId());
        } catch (NumberFormatException ex) {
            throw new WeComException("企业微信 AgentId 必须是数字");
        }
    }

    private boolean isReady() {
        return properties.isReady(features.isWecomEnabled());
    }

    private void invalidateToken() {
        accessToken = null;
        expiresAt = 0;
    }
}
