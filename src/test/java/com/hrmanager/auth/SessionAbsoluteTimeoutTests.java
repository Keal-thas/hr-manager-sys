package com.hrmanager.auth;

import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 即使一直在操作, 超过登录后的绝对上限也要重新登录. */
@TestPropertySource(properties = "hrms.session.absolute-timeout=300ms")
class SessionAbsoluteTimeoutTests extends AbstractApiTest {

    @Test
    void sessionExpiresAfterAbsoluteTimeout() throws Exception {
        MockHttpSession session = login("10001", "Admin1234");

        mockMvc.perform(get("/api/external/auth/me").session(session))
                .andExpect(status().isOk());

        Thread.sleep(400);

        mockMvc.perform(get("/api/external/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("登录已过期，请重新登录"));
    }
}
