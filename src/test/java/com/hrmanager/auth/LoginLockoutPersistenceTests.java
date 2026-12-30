package com.hrmanager.auth;

import com.hrmanager.support.AbstractApiTest;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 故意不加 @Transactional: 失败次数和锁定必须真正提交到数据库.
 * 带事务的测试会把整个用例包在一个事务里, 看不出服务方法自己回滚的问题.
 */
class LoginLockoutPersistenceTests extends AbstractApiTest {

    private static final String EMPLOYEE_NO = "10003";

    @Autowired
    private SysUserMapper userMapper;

    private SysUser original;

    @BeforeEach
    void remember() {
        original = find();
    }

    /** 这里的改动都真正提交了, 整行还原, 不影响别的用例用这个账号登录. */
    @AfterEach
    void restore() {
        userMapper.updateById(original);
    }

    @Test
    void failedAttemptsAndLockArePersisted() throws Exception {
        wrongLogin();
        assertEquals(1, find().getFailedAttempts().intValue());

        for (int i = 0; i < 4; i++) {
            wrongLogin();
        }
        SysUser locked = find();
        assertNotNull(locked.getLockedUntil());
        assertEquals(0, locked.getFailedAttempts().intValue());
    }

    @Test
    void adminPasswordResetUnlocksTheAccount() throws Exception {
        for (int i = 0; i < 5; i++) {
            wrongLogin();
        }

        mockMvc.perform(post("/api/internal/admin/users/reset-password?id=" + find().getId())
                        .session(login("10001", "Admin1234"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"Another123\"}"))
                .andExpect(status().isOk());

        assertNull(find().getLockedUntil());
    }

    private void wrongLogin() throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("employeeNo", EMPLOYEE_NO);
        body.put("password", "WrongPass1");
        mockMvc.perform(post("/api/internal/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    private SysUser find() {
        return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getEmployeeNo, EMPLOYEE_NO));
    }
}
