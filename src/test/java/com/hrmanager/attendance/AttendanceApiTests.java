package com.hrmanager.attendance;

import com.hrmanager.support.AbstractApiTest;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class AttendanceApiTests extends AbstractApiTest {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    @Test
    void adminCanListBatchesAndDownloadFiles() throws Exception {
        MockHttpSession admin = login("10001", "Admin1234");

        MvcResult batches = mockMvc.perform(get("/api/internal/admin/attendance/batches").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.records").isArray())
                .andReturn();
        Integer batchId = JsonPath.read(batches.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.records[0].id");

        mockMvc.perform(get("/api/internal/admin/attendance/batches/records?batchId=" + batchId).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(greaterThanOrEqualTo(4)));

        mockMvc.perform(get("/api/internal/admin/attendance/template").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(XLSX));

        mockMvc.perform(get("/api/internal/admin/attendance/penalty-template").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(XLSX));

        mockMvc.perform(get("/api/internal/admin/attendance/batches/export?id=" + batchId).session(admin))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(XLSX));
    }

    @Test
    void employeeCanReadAndConfirmAttendance() throws Exception {
        MockHttpSession employee = login("10004", "Emp123456");

        MvcResult current = mockMvc.perform(get("/api/external/my/attendance/current").session(employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNREAD"))
                .andReturn();
        Integer batchId = JsonPath.read(current.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.batchId");

        mockMvc.perform(get("/api/external/my/attendance/detail?batchId=" + batchId).session(employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READ"));

        mockMvc.perform(post("/api/external/my/attendance/confirm?batchId=" + batchId)
                        .session(employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agree\":true,\"signatureImage\":\"data:image/png;base64,AAAA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
    }

    @Test
    void confirmRequiresAgreement() throws Exception {
        MockHttpSession employee = login("10004", "Emp123456");

        MvcResult current = mockMvc.perform(get("/api/external/my/attendance/current").session(employee))
                .andExpect(status().isOk())
                .andReturn();
        Integer batchId = JsonPath.read(current.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.batchId");

        mockMvc.perform(post("/api/external/my/attendance/confirm?batchId=" + batchId)
                        .session(employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agree\":false,\"signatureImage\":\"data:image/png;base64,AAAA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请阅读并同意考勤内容"));
    }

    @Test
    void uploadRejectsInvalidMonth() throws Exception {
        MockHttpSession admin = login("10001", "Admin1234");
        MockMultipartFile file = new MockMultipartFile("file", "attendance.xlsx", XLSX.toString(), new byte[0]);

        mockMvc.perform(multipart("/api/internal/admin/attendance/upload")
                        .file(file)
                        .param("year", "2026")
                        .param("month", "13")
                        .param("mode", "NEW")
                        .session(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("考勤月份不合法"));
    }
}
