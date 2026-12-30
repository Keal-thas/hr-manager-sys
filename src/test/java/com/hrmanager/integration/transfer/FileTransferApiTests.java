package com.hrmanager.integration.transfer;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.support.AbstractApiTest;
import com.hrmanager.support.XlsxFixture;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 导入留痕和原文件保存, 连接真实的对象存储. */
class FileTransferApiTests extends AbstractApiTest {

    private static final String IMPORT = "/api/internal/admin/notices/recipients/import";

    @Autowired
    private SysUserMapper userMapper;

    @Test
    void recipientImportIsMatchedRecordedAndDownloadable() throws Exception {
        MockHttpSession admin = login("10001", "Admin1234");
        byte[] sheet = XlsxFixture.of("员工工号", "10003", "10003", "10004");

        mockMvc.perform(multipart(IMPORT).file(XlsxFixture.multipart("list.xlsx", sheet)).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        MvcResult logs = mockMvc.perform(get("/api/internal/admin/transfers")
                        .param("bizType", "NOTICE_RECIPIENT")
                        .param("success", "true")
                        .session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].rowCount").value(2))
                .andExpect(jsonPath("$.data.records[0].downloadable").value(true))
                .andReturn();
        Integer id = JsonPath.read(logs.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.records[0].id");

        mockMvc.perform(get("/api/internal/admin/transfers/file").param("id", String.valueOf(id)).session(admin))
                .andExpect(status().isOk())
                .andExpect(content().bytes(sheet));
    }

    @Test
    void failedImportKeepsReason() throws Exception {
        MockHttpSession admin = login("10001", "Admin1234");

        mockMvc.perform(multipart(IMPORT)
                        .file(XlsxFixture.multipart("wrong.xlsx", XlsxFixture.of("员工工号", "99999")))
                        .session(admin))
                .andExpect(jsonPath("$.code").value(1));

        mockMvc.perform(get("/api/internal/admin/transfers")
                        .param("bizType", "NOTICE_RECIPIENT")
                        .param("success", "false")
                        .session(admin))
                .andExpect(jsonPath("$.data.records[0].fileName").value("wrong.xlsx"))
                .andExpect(jsonPath("$.data.records[0].errorMessage").isNotEmpty());
    }

    @Test
    void transferRecordsNeedPermissionAndHrCannotTakeOverAdmin() throws Exception {
        MockHttpSession hr = login("10002", "Hr123456");

        mockMvc.perform(get("/api/internal/admin/transfers").session(hr)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/internal/admin/users/roles").session(hr))
                .andExpect(jsonPath("$.data[?(@.code=='ADMIN')]").isEmpty());
        mockMvc.perform(post("/api/internal/admin/users/reset-password")
                        .param("id", String.valueOf(userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                                .eq(SysUser::getEmployeeNo, "10001")).getId()))
                        .session(hr))
                .andExpect(jsonPath("$.code").value(1));
    }
}
