package com.hrmanager.config;

import com.hrmanager.config.seed.DemoDataInitializer;
import com.hrmanager.attendance.entity.AttendanceRecord;
import com.hrmanager.attendance.entity.AttendanceStatus;
import com.hrmanager.attendance.mapper.AttendanceBatchMapper;
import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.dept.mapper.SysDepartmentMapper;
import com.hrmanager.integration.storage.FileObjectMapper;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.entity.NoticeTarget;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
import com.hrmanager.notice.mapper.SysMessageMapper;
import com.hrmanager.user.mapper.SysUserMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "hrms.seed.demo=true",
        "hrms.seed.demo-employees=30",
        "hrms.seed.demo-months=2"
})
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DemoDataInitializerTests {

    private static final String HOST = env("HRMS_TEST_DB_HOST", "localhost");
    private static final String PORT = env("HRMS_TEST_DB_PORT", "3306");
    private static final String USER = env("HRMS_TEST_DB_USER", "root");
    private static final String PASSWORD = env("HRMS_TEST_DB_PASSWORD", "");
    private static final String SCHEMA = "hr_test_demo_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    private static final String URL = createSchema();

    private static String createSchema() {
        String adminUrl = "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8";
        try (Connection conn = DriverManager.getConnection(adminUrl, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE " + SCHEMA
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        } catch (Exception ex) {
            throw new IllegalStateException("无法创建演示数据测试库 " + SCHEMA, ex);
        }
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + SCHEMA
                + "?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true"
                + "&sessionVariables=sql_mode='STRICT_TRANS_TABLES,NO_ENGINE_SUBSTITUTION',time_zone='%2B08:00'"
                + "&connectionTimeZone=Asia/Shanghai&forceConnectionTimeZoneToSession=true";
    }

    private static String env(String name, String def) {
        String value = System.getenv(name);
        return value == null || value.trim().isEmpty() ? def : value;
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> URL);
        registry.add("spring.datasource.username", () -> USER);
        registry.add("spring.datasource.password", () -> PASSWORD);
    }

    @Autowired
    private DemoDataInitializer initializer;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysDepartmentMapper departmentMapper;

    @Autowired
    private AttendanceBatchMapper batchMapper;

    @Autowired
    private AttendanceRecordMapper recordMapper;

    @Autowired
    private MessageNoticeMapper noticeMapper;

    @Autowired
    private NoticeTemplateMapper templateMapper;

    @Autowired
    private SysMessageMapper messageMapper;

    @Autowired
    private FileObjectMapper fileObjectMapper;

    @Test
    void demoDataCreatesRichDatasetAndIsIdempotent() throws Exception {
        assertEquals(34L, userMapper.selectCount(null).longValue());
        assertTrue(departmentMapper.selectCount(null) > 8);
        assertEquals(2L, batchMapper.selectCount(null).longValue());
        assertTrue(recordMapper.selectCount(null) > 20L);

        Set<AttendanceStatus> statuses = recordMapper.selectList(null).stream()
                .map(AttendanceRecord::getStatus).collect(Collectors.toSet());
        assertTrue(statuses.size() >= 2);
        assertTrue(recordMapper.selectList(null).stream().anyMatch(record -> record.getSignatureKey() != null));
        assertTrue(messageMapper.selectCount(null) > 0);

        Set<NoticeTarget> targets = noticeMapper.selectList(null).stream()
                .map(MessageNotice::getTargetType).collect(Collectors.toSet());
        assertTrue(targets.contains(NoticeTarget.ALL));
        assertTrue(targets.contains(NoticeTarget.USER));
        assertTrue(targets.contains(NoticeTarget.DEPT));
        assertTrue(templateMapper.selectList(null).stream()
                .anyMatch(template -> template.getStatus() == EnableStatus.DISABLED));
        assertTrue(fileObjectMapper.selectCount(null) > 0);

        long users = userMapper.selectCount(null);
        long records = recordMapper.selectCount(null);
        long notices = noticeMapper.selectCount(null);
        initializer.run();
        assertEquals(users, userMapper.selectCount(null).longValue());
        assertEquals(records, recordMapper.selectCount(null).longValue());
        assertEquals(notices, noticeMapper.selectCount(null).longValue());
    }

    @AfterAll
    static void dropSchema() {
        String adminUrl = "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8";
        try (Connection conn = DriverManager.getConnection(adminUrl, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DROP DATABASE IF EXISTS " + SCHEMA);
        } catch (Exception ignored) {
            // 测试库留在本地也没关系, 下次运行超过 6 小时会被清掉
        }
    }
}
