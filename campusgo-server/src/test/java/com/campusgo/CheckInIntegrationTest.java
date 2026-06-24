package com.campusgo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000",
        "checkin.early-minutes=60",
        "checkin.late-minutes=30"
})
@AutoConfigureMockMvc
class CheckInIntegrationTest {

    private static final String PASSWORD = "testPass123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    @AfterEach
    void cleanTestData() {
        jdbcTemplate.update("""
                DELETE cr
                FROM check_in_record cr
                INNER JOIN activity a ON a.id = cr.activity_id
                WHERE a.title LIKE 'CheckIn Flow Test%'
                """);
        jdbcTemplate.update("""
                DELETE ar
                FROM activity_registration ar
                INNER JOIN activity a ON a.id = ar.activity_id
                WHERE a.title LIKE 'CheckIn Flow Test%'
                """);
        jdbcTemplate.update("DELETE FROM activity WHERE title LIKE 'CheckIn Flow Test%'");
        jdbcTemplate.update("""
                DELETE ur
                FROM sys_user_role ur
                INNER JOIN sys_user u ON u.id = ur.user_id
                WHERE u.username LIKE 'checkin_flow_%'
                   OR u.student_no LIKE 'CHECKIN_FLOW_%'
                """);
        jdbcTemplate.update("""
                DELETE FROM sys_user
                WHERE username LIKE 'checkin_flow_%'
                   OR student_no LIKE 'CHECKIN_FLOW_%'
                   OR email LIKE 'checkin_flow_%@example.com'
                """);
    }

    @Test
    void registeredStudentCanGetOwnQrCodeButOthersCannot() throws Exception {
        Fixture fixture = createRegisteredFixture("QrCode", true);

        mockMvc.perform(get("/api/registrations/{id}/qrcode", fixture.registrationId)
                        .header("Authorization", "Bearer " + fixture.studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty());

        createUserWithRole("checkin_flow_other_student", "CHECKIN_FLOW_OTHER_STUDENT", "STUDENT");
        String otherToken = loginAndReturnToken("checkin_flow_other_student");
        mockMvc.perform(get("/api/registrations/{id}/qrcode", fixture.registrationId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizerScansValidQrCodeSuccessfully() throws Exception {
        Fixture fixture = createRegisteredFixture("Scan", true);

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registrationNo").value(fixture.registrationNo))
                .andExpect(jsonPath("$.data.attendeeName").value("checkin_flow_student"))
                .andExpect(jsonPath("$.data.studentNo").value("CHECKIN_FLOW_STUDENT"))
                .andExpect(jsonPath("$.data.checkInType").value(1))
                .andExpect(jsonPath("$.data.checkInTypeText").value("扫码签到"));

        assertCheckInCount(fixture.activityId, 1);
        assertCheckInRecordCount(fixture.registrationId, 1);
    }

    @Test
    void invalidQrCodeReturns400() throws Exception {
        Fixture fixture = createRegisteredFixture("InvalidQr", true);

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content(scanJson("bad-token")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("无效的二维码凭证"));
    }

    @Test
    void qrCodeFromOtherActivityIsRejected() throws Exception {
        Fixture fixture = createRegisteredFixture("CrossActivityA", true);
        Long otherActivityId = createPublishedActivity("CheckIn Flow Test CrossActivityB", "checkin_flow_organizer", true);

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", otherActivityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该凭证不属于当前活动"));
    }

    @Test
    void cancelledRegistrationAndOutOfWindowActivityCannotCheckIn() throws Exception {
        Fixture cancelled = createRegisteredFixture("Cancelled", true);
        mockMvc.perform(post("/api/registrations/{id}/cancel", cancelled.registrationId)
                        .header("Authorization", "Bearer " + cancelled.studentToken)
                        .contentType("application/json")
                        .content("{\"reason\":\"cancel\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", cancelled.activityId)
                        .header("Authorization", "Bearer " + cancelled.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(cancelled.qrContent)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("当前报名状态不可签到"));

        Fixture outOfWindow = createRegisteredFixture("OutOfWindow", false);
        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", outOfWindow.activityId)
                        .header("Authorization", "Bearer " + outOfWindow.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(outOfWindow.qrContent)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("当前不在签到时间范围内"));
    }

    @Test
    void studentAndOtherOrganizerCannotCheckIn() throws Exception {
        Fixture fixture = createRegisteredFixture("Permission", true);

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.studentToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isForbidden());

        createUserWithRole("checkin_flow_other_organizer", "CHECKIN_FLOW_OTHER_ORG", "ORGANIZER");
        String otherOrganizerToken = loginAndReturnToken("checkin_flow_other_organizer");
        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + otherOrganizerToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isForbidden());
    }

    @Test
    void manualCheckInSucceedsAndDuplicateIsRejected() throws Exception {
        Fixture fixture = createRegisteredFixture("Manual", true);

        mockMvc.perform(post("/api/activities/{id}/check-ins/manual", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content("{\"registrationId\":%d,\"remark\":\"camera unavailable\"}".formatted(fixture.registrationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkInType").value(2))
                .andExpect(jsonPath("$.data.checkInTypeText").value("手动签到"));

        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该报名记录已签到"));
        assertCheckInCount(fixture.activityId, 1);
        assertCheckInRecordCount(fixture.registrationId, 1);
    }

    @Test
    void checkInRecordsVisibleToOwnerOrAdminAndMyStatusIsScoped() throws Exception {
        Fixture fixture = createRegisteredFixture("ListAndStatus", true);
        mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .contentType("application/json")
                        .content(scanJson(fixture.qrContent)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/activities/{id}/check-ins", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken)
                        .param("keyword", fixture.registrationNo)
                        .param("checkInType", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].registrationNo").value(fixture.registrationNo));

        createUserWithRole("checkin_flow_admin", "CHECKIN_FLOW_ADMIN", "ADMIN");
        mockMvc.perform(get("/api/activities/{id}/check-ins", fixture.activityId)
                        .header("Authorization", "Bearer " + loginAndReturnToken("checkin_flow_admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/registrations/{id}/check-in-status", fixture.registrationId)
                        .header("Authorization", "Bearer " + fixture.studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkedIn").value(true));

        createUserWithRole("checkin_flow_other_student", "CHECKIN_FLOW_OTHER_STUDENT", "STUDENT");
        mockMvc.perform(get("/api/registrations/{id}/check-in-status", fixture.registrationId)
                        .header("Authorization", "Bearer " + loginAndReturnToken("checkin_flow_other_student")))
                .andExpect(status().isForbidden());
    }

    @Test
    void concurrentDuplicateScanOnlyCreatesOneRecord() throws Exception {
        Fixture fixture = createRegisteredFixture("Concurrent", true);
        ExecutorService executorService = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> tasks = List.of(
                concurrentScanTask(fixture, ready, start),
                concurrentScanTask(fixture, ready, start)
        );
        List<java.util.concurrent.Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> task : tasks) {
            futures.add(executorService.submit(task));
        }
        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (java.util.concurrent.Future<Integer> future : futures) {
            statuses.add(future.get(10, TimeUnit.SECONDS));
        }
        executorService.shutdown();
        assertThat(executorService.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

        assertThat(statuses).containsExactlyInAnyOrder(200, 400);
        assertCheckInCount(fixture.activityId, 1);
        assertCheckInRecordCount(fixture.registrationId, 1);
    }

    private Callable<Integer> concurrentScanTask(Fixture fixture, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/activities/{id}/check-ins/scan", fixture.activityId)
                            .header("Authorization", "Bearer " + fixture.organizerToken)
                            .contentType("application/json")
                            .content(scanJson(fixture.qrContent)))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };
    }

    private Fixture createRegisteredFixture(String suffix, boolean inCheckInWindow) throws Exception {
        createUserWithRole("checkin_flow_organizer", "CHECKIN_FLOW_ORG", "ORGANIZER");
        createUserWithRole("checkin_flow_student", "CHECKIN_FLOW_STUDENT", "STUDENT");
        Long activityId = createPublishedActivity("CheckIn Flow Test " + suffix, "checkin_flow_organizer", inCheckInWindow);
        String studentToken = loginAndReturnToken("checkin_flow_student");
        String organizerToken = loginAndReturnToken("checkin_flow_organizer");
        String response = mockMvc.perform(post("/api/activities/{id}/registrations", activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.qrToken").doesNotExist())
                .andExpect(jsonPath("$.data.qrCodeUrl").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode data = objectMapper.readTree(response).path("data");
        Long registrationId = data.path("id").asLong();
        String registrationNo = data.path("registrationNo").asText();
        String token = jdbcTemplate.queryForObject(
                "SELECT qr_token FROM activity_registration WHERE id = ?",
                String.class,
                registrationId
        );
        return new Fixture(activityId, registrationId, registrationNo, "CG1:" + token, studentToken, organizerToken);
    }

    private String scanJson(String qrContent) {
        return "{\"qrContent\":\"%s\"}".formatted(qrContent);
    }

    private void assertCheckInCount(Long activityId, int expected) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT check_in_count FROM activity WHERE id = ?",
                Integer.class,
                activityId
        );
        assertThat(count).isEqualTo(expected);
    }

    private void assertCheckInRecordCount(Long registrationId, int expected) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM check_in_record WHERE registration_id = ?",
                Integer.class,
                registrationId
        );
        assertThat(count).isEqualTo(expected);
    }

    private void createUserWithRole(String username, String studentNo, String roleCode) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username = ?",
                Integer.class,
                username
        );
        if (exists != null && exists > 0) {
            return;
        }
        jdbcTemplate.update("""
                INSERT INTO sys_user (username, password, real_name, student_no, email, status)
                VALUES (?, ?, ?, ?, ?, 1)
                """,
                username,
                passwordEncoder.encode(PASSWORD),
                username,
                studentNo,
                username + "@example.com"
        );
        jdbcTemplate.update("""
                INSERT INTO sys_user_role (user_id, role_id)
                SELECT u.id, r.id
                FROM sys_user u, sys_role r
                WHERE u.username = ?
                  AND r.role_code = ?
                """, username, roleCode);
    }

    private Long createPublishedActivity(String title, String organizerUsername, boolean inCheckInWindow) {
        Long organizerId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE username = ?",
                Long.class,
                organizerUsername
        );
        Long categoryId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM activity_category
                WHERE status = 1
                ORDER BY sort_order ASC, id ASC
                LIMIT 1
                """, Long.class);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime activityStartTime = inCheckInWindow ? now.plusMinutes(10) : now.plusHours(3);
        LocalDateTime activityEndTime = activityStartTime.plusHours(2);
        jdbcTemplate.update("""
                INSERT INTO activity (
                    title, summary, content, cover_image, category_id,
                    organizer_id, organizer_name, location,
                    registration_start_time, registration_end_time,
                    activity_start_time, activity_end_time,
                    max_participants, registration_count, check_in_count,
                    status, publish_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 100, 0, 0, 2, ?)
                """,
                title,
                "Check-in flow summary",
                "Check-in flow detail.",
                "https://example.com/checkin-cover.png",
                categoryId,
                organizerId,
                "CheckIn Flow Organizer",
                "Campus Hall",
                Timestamp.valueOf(now.minusDays(1)),
                Timestamp.valueOf(now.plusDays(1)),
                Timestamp.valueOf(activityStartTime),
                Timestamp.valueOf(activityEndTime),
                Timestamp.valueOf(now)
        );
        return jdbcTemplate.queryForObject("SELECT id FROM activity WHERE title = ?", Long.class, title);
    }

    private String loginAndReturnToken(String username) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s"
                                }
                                """.formatted(username, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        return root.path("data").path("token").asText();
    }

    private record Fixture(
            Long activityId,
            Long registrationId,
            String registrationNo,
            String qrContent,
            String studentToken,
            String organizerToken
    ) {
    }
}
