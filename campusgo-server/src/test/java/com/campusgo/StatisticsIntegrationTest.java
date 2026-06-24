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

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000"
})
@AutoConfigureMockMvc
class StatisticsIntegrationTest {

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
                WHERE a.title LIKE 'Stats Test%'
                """);
        jdbcTemplate.update("""
                DELETE ar
                FROM activity_registration ar
                INNER JOIN activity a ON a.id = ar.activity_id
                WHERE a.title LIKE 'Stats Test%'
                """);
        jdbcTemplate.update("DELETE FROM activity WHERE title LIKE 'Stats Test%'");
        jdbcTemplate.update("""
                DELETE ur
                FROM sys_user_role ur
                INNER JOIN sys_user u ON u.id = ur.user_id
                WHERE u.username LIKE 'stats_test_%'
                   OR u.student_no LIKE 'STATS_TEST_%'
                """);
        jdbcTemplate.update("""
                DELETE FROM sys_user
                WHERE username LIKE 'stats_test_%'
                   OR student_no LIKE 'STATS_TEST_%'
                   OR email LIKE 'stats_test_%@example.com'
                """);
    }

    @Test
    void organizerCanReadOwnActivityStatisticsWithCorrectCounts() throws Exception {
        Fixture fixture = createStatisticsFixture();

        String response = mockMvc.perform(get("/api/activities/{id}/statistics", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activityId").value(fixture.activityId))
                .andExpect(jsonPath("$.data.registrationCount").value(2))
                .andExpect(jsonPath("$.data.checkInCount").value(2))
                .andExpect(jsonPath("$.data.remainingSlots").value(2))
                .andExpect(jsonPath("$.data.registeredCount").value(2))
                .andExpect(jsonPath("$.data.cancelledCount").value(1))
                .andExpect(jsonPath("$.data.waitlistedCount").value(1))
                .andExpect(jsonPath("$.data.invalidCount").value(1))
                .andExpect(jsonPath("$.data.scanCheckInCount").value(1))
                .andExpect(jsonPath("$.data.manualCheckInCount").value(1))
                .andExpect(jsonPath("$.data.recentCheckIns.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode data = objectMapper.readTree(response).path("data");
        assertThat(data.path("registrationRate").decimalValue()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(data.path("checkInRate").decimalValue()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    void organizerCannotReadOtherOrganizerActivityStatistics() throws Exception {
        Fixture fixture = createStatisticsFixture();

        mockMvc.perform(get("/api/activities/{id}/statistics", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.otherOrganizerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotReadActivityStatistics() throws Exception {
        Fixture fixture = createStatisticsFixture();

        mockMvc.perform(get("/api/activities/{id}/statistics", fixture.activityId)
                        .header("Authorization", "Bearer " + fixture.studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadDashboardOverviewWithDatabaseTotals() throws Exception {
        createStatisticsFixture();
        String adminToken = loginAndReturnToken("stats_test_admin");

        String response = mockMvc.perform(get("/api/admin/dashboard/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode data = objectMapper.readTree(response).path("data");
        assertThat(data.path("totalUsers").asLong()).isEqualTo(count("SELECT COUNT(*) FROM sys_user"));
        assertThat(data.path("totalActivities").asLong()).isEqualTo(count("SELECT COUNT(*) FROM activity"));
        assertThat(data.path("pendingReviewActivities").asLong()).isEqualTo(count("SELECT COUNT(*) FROM activity WHERE status = 1"));
        assertThat(data.path("publishedActivities").asLong()).isEqualTo(count("SELECT COUNT(*) FROM activity WHERE status = 2"));
        assertThat(data.path("totalRegistrations").asLong()).isEqualTo(count("SELECT COUNT(*) FROM activity_registration"));
        assertThat(data.path("totalCheckIns").asLong()).isEqualTo(count("SELECT COUNT(*) FROM check_in_record"));
        assertThat(data.path("recentActivities").size()).isLessThanOrEqualTo(5);
    }

    @Test
    void nonAdminCannotReadDashboardOverview() throws Exception {
        createStatisticsFixture();

        mockMvc.perform(get("/api/admin/dashboard/overview")
                        .header("Authorization", "Bearer " + loginAndReturnToken("stats_test_organizer")))
                .andExpect(status().isForbidden());
    }

    private Fixture createStatisticsFixture() throws Exception {
        createUserWithRole("stats_test_organizer", "STATS_TEST_ORGANIZER", "ORGANIZER");
        createUserWithRole("stats_test_other_organizer", "STATS_TEST_OTHER_ORGANIZER", "ORGANIZER");
        createUserWithRole("stats_test_student", "STATS_TEST_STUDENT", "STUDENT");
        createUserWithRole("stats_test_student_two", "STATS_TEST_STUDENT_TWO", "STUDENT");
        createUserWithRole("stats_test_student_cancelled", "STATS_TEST_STUDENT_CANCELLED", "STUDENT");
        createUserWithRole("stats_test_student_waitlisted", "STATS_TEST_STUDENT_WAITLISTED", "STUDENT");
        createUserWithRole("stats_test_student_invalid", "STATS_TEST_STUDENT_INVALID", "STUDENT");
        createUserWithRole("stats_test_admin", "STATS_TEST_ADMIN", "ADMIN");

        Long activityId = createPublishedActivity();
        Long firstRegistrationId = createRegistration(activityId, "stats_test_student", 1, "REG-STATS-001", "token-stats-001");
        Long secondRegistrationId = createRegistration(activityId, "stats_test_student_two", 1, "REG-STATS-002", "token-stats-002");
        createRegistration(activityId, "stats_test_student_cancelled", 0, "REG-STATS-003", "token-stats-003");
        createRegistration(activityId, "stats_test_student_waitlisted", 2, "REG-STATS-004", "token-stats-004");
        createRegistration(activityId, "stats_test_student_invalid", 3, "REG-STATS-005", "token-stats-005");
        createCheckIn(firstRegistrationId, activityId, "stats_test_student", "stats_test_organizer", 1);
        createCheckIn(secondRegistrationId, activityId, "stats_test_student_two", "stats_test_admin", 2);
        jdbcTemplate.update("UPDATE activity SET registration_count = 2, check_in_count = 2 WHERE id = ?", activityId);

        return new Fixture(
                activityId,
                loginAndReturnToken("stats_test_organizer"),
                loginAndReturnToken("stats_test_other_organizer"),
                loginAndReturnToken("stats_test_student")
        );
    }

    private Long createPublishedActivity() {
        Long organizerId = userId("stats_test_organizer");
        Long categoryId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM activity_category
                WHERE status = 1
                ORDER BY sort_order ASC, id ASC
                LIMIT 1
                """, Long.class);
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO activity (
                    title, summary, content, cover_image, category_id,
                    organizer_id, organizer_name, location,
                    registration_start_time, registration_end_time,
                    activity_start_time, activity_end_time,
                    max_participants, registration_count, check_in_count,
                    status, publish_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 4, 0, 0, 2, ?)
                """,
                "Stats Test Published Activity",
                "Stats summary",
                "Stats detail",
                null,
                categoryId,
                organizerId,
                "Stats Organizer",
                "Stats Hall",
                Timestamp.valueOf(now.minusDays(1)),
                Timestamp.valueOf(now.plusDays(1)),
                Timestamp.valueOf(now.plusDays(2)),
                Timestamp.valueOf(now.plusDays(2).plusHours(2)),
                Timestamp.valueOf(now)
        );
        return jdbcTemplate.queryForObject("SELECT id FROM activity WHERE title = ?", Long.class, "Stats Test Published Activity");
    }

    private Long createRegistration(Long activityId, String username, int status, String registrationNo, String qrToken) {
        jdbcTemplate.update("""
                INSERT INTO activity_registration (
                    activity_id, user_id, qr_token, registration_no, status
                )
                VALUES (?, ?, ?, ?, ?)
                """, activityId, userId(username), qrToken, registrationNo, status);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE registration_no = ?",
                Long.class,
                registrationNo
        );
    }

    private void createCheckIn(Long registrationId, Long activityId, String username, String operatorUsername, int type) {
        jdbcTemplate.update("""
                INSERT INTO check_in_record (
                    registration_id, activity_id, user_id, operator_id, check_in_type, check_in_time
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                registrationId,
                activityId,
                userId(username),
                userId(operatorUsername),
                type,
                Timestamp.valueOf(LocalDateTime.now().minusMinutes(type))
        );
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

    private Long userId(String username) {
        return jdbcTemplate.queryForObject("SELECT id FROM sys_user WHERE username = ?", Long.class, username);
    }

    private long count(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0L : value;
    }

    private String loginAndReturnToken(String username) throws Exception {
        String response = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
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
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private record Fixture(
            Long activityId,
            String organizerToken,
            String otherOrganizerToken,
            String studentToken
    ) {
    }
}
