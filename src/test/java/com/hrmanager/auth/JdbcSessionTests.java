package com.hrmanager.auth;

import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import javax.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 生产用的数据库会话: 只凭 Cookie 识别登录, 登出后失效. */
@TestPropertySource(properties = "spring.session.store-type=jdbc")
class JdbcSessionTests extends AbstractApiTest {

    @Test
    void cookieIdentifiesTheSessionStoredInTheDatabase() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("employeeNo", "10001");
        body.put("password", "Admin1234");
        Cookie cookie = mockMvc.perform(post("/api/internal/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertNotNull(cookie);

        mockMvc.perform(get("/api/external/auth/me").cookie(cookie)).andExpect(status().isOk());
        mockMvc.perform(post("/api/internal/auth/logout").cookie(cookie)).andExpect(status().isOk());
        mockMvc.perform(get("/api/external/auth/me").cookie(cookie)).andExpect(status().isUnauthorized());
    }
}
