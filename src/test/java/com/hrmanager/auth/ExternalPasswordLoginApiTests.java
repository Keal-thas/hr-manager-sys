package com.hrmanager.auth;

import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
@TestPropertySource(properties = "hrms.feature.external-password-login-enabled=true")
class ExternalPasswordLoginApiTests extends AbstractApiTest {

    @Test
    void loginOptionsShowsEnabled() throws Exception {
        mockMvc.perform(get("/api/external/auth/login-options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordLoginEnabled").value(true));
    }

    @Test
    void passwordLoginWorksWhenEnabled() throws Exception {
        mockMvc.perform(post("/api/external/auth/password-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeNo\":\"10003\",\"password\":\"Emp123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.employeeNo").value("10003"));
    }
}
