package com.hrmanager.auth;

import com.hrmanager.integration.wecom.WeComClient;
import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class WeComLoginApiTests extends AbstractApiTest {

    @MockBean
    private WeComClient weComClient;

    @Test
    void wecomUserIdLogsInWithoutPassword() throws Exception {
        // 种子用户没有填企微 UserID, 按工号回退匹配
        when(weComClient.userIdOfLoginCode("code-1")).thenReturn("10001");

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/api/external/auth/wecom-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"code-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.employeeNo").value("10001"))
                .andReturn().getRequest().getSession();

        mockMvc.perform(get("/api/external/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.employeeNo").value("10001"));
    }

    @Test
    void unboundWecomUserIsRejected() throws Exception {
        when(weComClient.userIdOfLoginCode("code-2")).thenReturn("nobody");

        mockMvc.perform(post("/api/external/auth/wecom-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"code-2\"}"))
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.message").value("企业微信账号未绑定员工，请联系管理员"));
    }

    @Test
    void missingCodeIsRejected() throws Exception {
        mockMvc.perform(post("/api/external/auth/wecom-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.message").value("缺少企业微信登录 code"));
    }

    @Test
    void h5OauthCodeLogsIn() throws Exception {
        when(weComClient.userIdOfOAuthCode("code-3")).thenReturn("10001");

        mockMvc.perform(post("/api/external/auth/wecom-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"code-3\",\"oauth\":true}"))
                .andExpect(jsonPath("$.data.user.employeeNo").value("10001"));
    }

    @Test
    void entryHasNoUrlWhenWecomIsOff() throws Exception {
        mockMvc.perform(get("/api/external/auth/wecom-entry").param("redirectUri", "https://hr.example.com/external/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void externalPasswordLoginIsOffByDefault() throws Exception {
        mockMvc.perform(get("/api/external/auth/login-options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordLoginEnabled").value(false));
    }

    @Test
    void externalPasswordLoginIsRejectedWhenOff() throws Exception {
        mockMvc.perform(post("/api/external/auth/password-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeNo\":\"10003\",\"password\":\"Emp123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("工号密码登录未启用"));
    }
}
