package com.hrmanager.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.support.AbstractApiTest;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 账号, 密码和权限的变更对已登录的会话立即生效. */
@Transactional
class SessionRevocationTests extends AbstractApiTest {

    @Autowired
    private SysUserMapper userMapper;

    @Test
    void disablingAnAccountEndsItsSessionsEvenAfterReEnabling() throws Exception {
        MockHttpSession employee = login("10003", "Emp123456");
        MockHttpSession another = login("10003", "Emp123456");
        MockHttpSession admin = login("10001", "Admin1234");

        adminPost(admin, "/api/internal/admin/users/status?id=" + userId(), "{\"status\":\"DISABLED\"}");
        assertRevoked(employee);

        adminPost(admin, "/api/internal/admin/users/status?id=" + userId(), "{\"status\":\"ACTIVE\"}");
        assertRevoked(another);
    }

    @Test
    void resettingThePasswordEndsExistingSessionsOnly() throws Exception {
        MockHttpSession employee = login("10003", "Emp123456");
        MockHttpSession admin = login("10001", "Admin1234");

        adminPost(admin, "/api/internal/admin/users/reset-password?id=" + userId(), "{\"newPassword\":\"Another123\"}");

        assertRevoked(employee);
        mockMvc.perform(get("/api/external/auth/me").session(login("10003", "Another123"))).andExpect(status().isOk());
        mockMvc.perform(get("/api/external/auth/me").session(admin)).andExpect(status().isOk());
    }

    @Test
    void changingOwnPasswordKeepsOnlyTheCurrentSession() throws Exception {
        MockHttpSession current = login("10003", "Emp123456");
        MockHttpSession other = login("10003", "Emp123456");

        mockMvc.perform(post("/api/internal/auth/change-password").session(current)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Emp123456\",\"newPassword\":\"Another123\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/external/auth/me").session(current)).andExpect(status().isOk());
        assertRevoked(other);
    }

    @Test
    void roleChangeAppliesToTheNextRequest() throws Exception {
        MockHttpSession employee = login("10003", "Emp123456");
        MockHttpSession admin = login("10001", "Admin1234");
        mockMvc.perform(get("/api/internal/admin/users").session(employee)).andExpect(status().isForbidden());

        SysUser user = userMapper.selectById(userId());
        user.setRoleId(userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getEmployeeNo, "10001"))
                .getRoleId());
        adminPost(admin, "/api/internal/admin/users/update?id=" + user.getId(), json(user));

        mockMvc.perform(get("/api/internal/admin/users").session(employee)).andExpect(status().isOk());
    }

    private void adminPost(MockHttpSession admin, String path, String body) throws Exception {
        mockMvc.perform(post(path).session(admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private void assertRevoked(MockHttpSession session) throws Exception {
        mockMvc.perform(get("/api/external/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("登录已失效，请重新登录"));
    }

    private Long userId() {
        return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getEmployeeNo, "10003")).getId();
    }
}
