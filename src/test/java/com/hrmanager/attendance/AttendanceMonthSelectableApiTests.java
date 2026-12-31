package com.hrmanager.attendance;

import com.hrmanager.support.AbstractApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
@TestPropertySource(properties = "hrms.feature.attendance-month-selectable=true")
class AttendanceMonthSelectableApiTests extends AbstractApiTest {

    @Test
    void meExposesAttendanceMonthSelectableFeature() throws Exception {
        MockHttpSession employee = login("10004", "Emp123456");

        mockMvc.perform(get("/api/external/auth/me").session(employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attendanceMonthSelectable").value(true));
    }
}
