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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000"
})
@AutoConfigureMockMvc
class RegistrationIntegrationTest {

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
                DELETE ar
                FROM activity_registration ar
                INNER JOIN activity a ON a.id = ar.activity_id
                WHERE a.title LIKE 'Registration Flow Test%'
                """);
        jdbcTemplate.update("DELETE FROM activity WHERE title LIKE 'Registration Flow Test%'");
        jdbcTemplate.update("""
                DELETE ur
                FROM sys_user_role ur
                INNER JOIN sys_user u ON u.id = ur.user_id
                WHERE u.username LIKE 'registration_flow_%'
                   OR u.student_no LIKE 'REG_FLOW_%'
                """);
        jdbcTemplate.update("""
                DELETE FROM sys_user
                WHERE username LIKE 'registration_flow_%'
                   OR student_no LIKE 'REG_FLOW_%'
                   OR email LIKE 'registration_flow_%@example.com'
                """);
    }

    @Test
    void studentRegistersPublishedActivitySuccessfully() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student", "REG_FLOW_STUDENT", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Register", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));

        String response = register(activityId, loginAndReturnToken("registration_flow_student"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registrationNo").isNotEmpty())
                .andExpect(jsonPath("$.data.qrToken").doesNotExist())
                .andExpect(jsonPath("$.data.qrCodeUrl").isNotEmpty())
                .andExpect(jsonPath("$.data.registrationStatus").value(1))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long registrationId = objectMapper.readTree(response).path("data").path("id").asLong();
        assertThat(registrationId).isPositive();
        assertThat(qrTokenOf(registrationId)).isNotBlank();
        assertRegistrationCount(activityId, 1);
    }

    @Test
    void duplicateRegistrationFails() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student", "REG_FLOW_STUDENT", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Duplicate", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        String token = loginAndReturnToken("registration_flow_student");

        register(activityId, token).andExpect(status().isOk());
        register(activityId, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("您已报名该活动"));
        assertRegistrationCount(activityId, 1);
    }

    @Test
    void fullActivityRejectsNextRegistration() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student1", "REG_FLOW_STUDENT1", "STUDENT");
        createUserWithRole("registration_flow_student2", "REG_FLOW_STUDENT2", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Full", "registration_flow_owner", 1,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));

        register(activityId, loginAndReturnToken("registration_flow_student1")).andExpect(status().isOk());
        register(activityId, loginAndReturnToken("registration_flow_student2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("活动名额已满"));
        assertRegistrationCount(activityId, 1);
    }

    @Test
    void unlimitedActivityAllowsMultipleRegistrations() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student1", "REG_FLOW_STUDENT1", "STUDENT");
        createUserWithRole("registration_flow_student2", "REG_FLOW_STUDENT2", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Unlimited", "registration_flow_owner", 0,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));

        register(activityId, loginAndReturnToken("registration_flow_student1")).andExpect(status().isOk());
        register(activityId, loginAndReturnToken("registration_flow_student2")).andExpect(status().isOk());
        assertRegistrationCount(activityId, 2);
    }

    @Test
    void registrationBeforeStartOrAfterEndFails() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student", "REG_FLOW_STUDENT", "STUDENT");
        String token = loginAndReturnToken("registration_flow_student");
        Long notStartedActivityId = createPublishedActivity("Registration Flow Test Not Started", "registration_flow_owner", 10,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2));
        Long closedActivityId = createPublishedActivity("Registration Flow Test Closed", "registration_flow_owner", 10,
                LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(1));

        register(notStartedActivityId, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("活动报名尚未开始"));
        register(closedActivityId, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("活动报名已截止"));
    }

    @Test
    void cannotRegisterOwnActivity() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        Long activityId = createPublishedActivity("Registration Flow Test Own", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));

        register(activityId, loginAndReturnToken("registration_flow_owner"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("不能报名自己创建的活动"));
    }

    @Test
    void cancelThenRegisterAgainReusesRecordAndRefreshesNoAndToken() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student", "REG_FLOW_STUDENT", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test ReRegister", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        String token = loginAndReturnToken("registration_flow_student");

        JsonNode first = objectMapper.readTree(register(activityId, token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()).path("data");
        Long registrationId = first.path("id").asLong();
        String firstRegistrationNo = first.path("registrationNo").asText();
        String firstQrToken = qrTokenOf(registrationId);
        assertRegistrationCount(activityId, 1);

        cancel(registrationId, token, "personal reason")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registrationStatus").value(0));
        assertRegistrationCount(activityId, 0);

        cancel(registrationId, token, "again")
                .andExpect(status().isBadRequest());
        assertRegistrationCount(activityId, 0);

        JsonNode second = objectMapper.readTree(register(activityId, token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()).path("data");
        assertThat(second.path("id").asLong()).isEqualTo(registrationId);
        assertThat(second.path("registrationNo").asText()).isNotEqualTo(firstRegistrationNo);
        assertThat(qrTokenOf(registrationId)).isNotEqualTo(firstQrToken);
        assertThat(second.path("registrationStatus").asInt()).isEqualTo(1);
        assertRegistrationCount(activityId, 1);
    }

    @Test
    void myRegistrationListAndDetailAreScopedToCurrentUser() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student1", "REG_FLOW_STUDENT1", "STUDENT");
        createUserWithRole("registration_flow_student2", "REG_FLOW_STUDENT2", "STUDENT");
        Long ownActivityId = createPublishedActivity("Registration Flow Test Mine", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        Long otherActivityId = createPublishedActivity("Registration Flow Test Other", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        String student1Token = loginAndReturnToken("registration_flow_student1");
        String student2Token = loginAndReturnToken("registration_flow_student2");

        Long ownRegistrationId = objectMapper.readTree(register(ownActivityId, student1Token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()).path("data").path("id").asLong();
        Long otherRegistrationId = objectMapper.readTree(register(otherActivityId, student2Token)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(get("/api/registrations/my")
                        .header("Authorization", "Bearer " + student1Token)
                        .param("keyword", "Mine")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(ownRegistrationId));

        mockMvc.perform(get("/api/registrations/{id}", ownRegistrationId)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activityContent").value("Registration flow detail."));

        mockMvc.perform(get("/api/registrations/{id}", otherRegistrationId)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isNotFound());
    }

    @Test
    void activityRegistrationStatusRequiresLoginAndReturnsNullWhenNotRegistered() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student", "REG_FLOW_STUDENT", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Status", "registration_flow_owner", 10,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));

        mockMvc.perform(get("/api/activities/{id}/registration", activityId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(get("/api/activities/{id}/registration", activityId)
                        .header("Authorization", "Bearer " + loginAndReturnToken("registration_flow_student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void concurrentRegistrationOnlyAllowsOneWhenCapacityIsOne() throws Exception {
        createUserWithRole("registration_flow_owner", "REG_FLOW_OWNER", "ORGANIZER");
        createUserWithRole("registration_flow_student1", "REG_FLOW_STUDENT1", "STUDENT");
        createUserWithRole("registration_flow_student2", "REG_FLOW_STUDENT2", "STUDENT");
        Long activityId = createPublishedActivity("Registration Flow Test Concurrent", "registration_flow_owner", 1,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        List<String> tokens = List.of(
                loginAndReturnToken("registration_flow_student1"),
                loginAndReturnToken("registration_flow_student2")
        );

        ExecutorService executorService = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> tasks = tokens.stream()
                .<Callable<Integer>>map(token -> () -> {
                    ready.countDown();
                    start.await();
                    return register(activityId, token).andReturn().getResponse().getStatus();
                })
                .toList();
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
        assertRegistrationCount(activityId, 1);
        Integer registeredCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM activity_registration
                WHERE activity_id = ?
                  AND status = 1
                """, Integer.class, activityId);
        assertThat(registeredCount).isEqualTo(1);
    }

    private org.springframework.test.web.servlet.ResultActions register(Long activityId, String token) throws Exception {
        return mockMvc.perform(post("/api/activities/{id}/registrations", activityId)
                .header("Authorization", "Bearer " + token));
    }

    private org.springframework.test.web.servlet.ResultActions cancel(Long registrationId, String token, String reason) throws Exception {
        return mockMvc.perform(post("/api/registrations/{id}/cancel", registrationId)
                .header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .content("{\"reason\":\"%s\"}".formatted(reason)));
    }

    private void assertRegistrationCount(Long activityId, int expected) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT registration_count FROM activity WHERE id = ?",
                Integer.class,
                activityId
        );
        assertThat(count).isEqualTo(expected);
    }

    private String qrTokenOf(Long registrationId) {
        return jdbcTemplate.queryForObject(
                "SELECT qr_token FROM activity_registration WHERE id = ?",
                String.class,
                registrationId
        );
    }

    private void createUserWithRole(String username, String studentNo, String roleCode) {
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

    private Long createPublishedActivity(
            String title,
            String organizerUsername,
            int maxParticipants,
            LocalDateTime registrationStartTime,
            LocalDateTime registrationEndTime
    ) {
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
        LocalDateTime activityStartTime = LocalDateTime.now().plusDays(3);
        LocalDateTime activityEndTime = LocalDateTime.now().plusDays(3).plusHours(2);
        jdbcTemplate.update("""
                INSERT INTO activity (
                    title, summary, content, cover_image, category_id,
                    organizer_id, organizer_name, location,
                    registration_start_time, registration_end_time,
                    activity_start_time, activity_end_time,
                    max_participants, registration_count, check_in_count,
                    status, publish_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 0, 2, ?)
                """,
                title,
                "Registration flow summary",
                "Registration flow detail.",
                "https://example.com/registration-cover.png",
                categoryId,
                organizerId,
                "Registration Flow Organizer",
                "Campus Hall",
                Timestamp.valueOf(registrationStartTime),
                Timestamp.valueOf(registrationEndTime),
                Timestamp.valueOf(activityStartTime),
                Timestamp.valueOf(activityEndTime),
                maxParticipants,
                Timestamp.valueOf(LocalDateTime.now())
        );
        return jdbcTemplate.queryForObject(
                "SELECT id FROM activity WHERE title = ?",
                Long.class,
                title
        );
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
}
