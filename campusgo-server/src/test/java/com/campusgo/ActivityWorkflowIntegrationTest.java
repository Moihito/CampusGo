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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000"
})
@AutoConfigureMockMvc
class ActivityWorkflowIntegrationTest {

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
        jdbcTemplate.update("DELETE FROM activity WHERE title LIKE 'Activity Flow Test%'");
        jdbcTemplate.update("""
                DELETE ur
                FROM sys_user_role ur
                INNER JOIN sys_user u ON u.id = ur.user_id
                WHERE u.username LIKE 'activity_flow_%'
                   OR u.student_no LIKE 'ACTIVITY_FLOW_%'
                """);
        jdbcTemplate.update("""
                DELETE FROM sys_user
                WHERE username LIKE 'activity_flow_%'
                   OR student_no LIKE 'ACTIVITY_FLOW_%'
                   OR email LIKE 'activity_flow_%@example.com'
                """);
    }

    @Test
    void organizerCreatesDraftSubmitsAdminApprovesAndPublicCanReadDetail() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_admin", "ACTIVITY_FLOW_ADMIN", "ADMIN");

        String organizerToken = loginAndReturnToken("activity_flow_organizer");
        String adminToken = loginAndReturnToken("activity_flow_admin");

        String draftResponse = mockMvc.perform(post("/api/activities/drafts")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType("application/json")
                        .content(activityDraftJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("Activity Flow Test Demo"))
                .andExpect(jsonPath("$.data.status").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long activityId = objectMapper.readTree(draftResponse).path("data").path("id").asLong();
        assertThat(activityId).isPositive();

        mockMvc.perform(get("/api/activities/{id}", activityId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));

        mockMvc.perform(post("/api/activities/{id}/submit", activityId)
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.statusText").value("待审核"));

        mockMvc.perform(post("/api/admin/activities/{id}/approve", activityId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"auditRemark\":\"approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.statusText").value("已发布"))
                .andExpect(jsonPath("$.data.publishTime").isNotEmpty());

        mockMvc.perform(get("/api/activities/{id}", activityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("Activity Flow Test Demo"))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.content").value("Public activity detail content."));
    }

    @Test
    void publicListOnlyReturnsPublishedActivitiesAndSupportsCategoryFilter() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_admin", "ACTIVITY_FLOW_ADMIN", "ADMIN");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");
        String adminToken = loginAndReturnToken("activity_flow_admin");
        Long categoryId = firstCategoryId();

        saveDraftAndReturnId(organizerToken, "Activity Flow Test Draft");

        Long pendingId = saveDraftAndReturnId(organizerToken, "Activity Flow Test Pending");
        submit(pendingId, organizerToken);

        Long publishedId = saveDraftAndReturnId(organizerToken, "Activity Flow Test Published");
        submit(publishedId, organizerToken);
        approve(publishedId, adminToken);

        mockMvc.perform(get("/api/activities")
                        .param("categoryId", String.valueOf(categoryId))
                        .param("keyword", "Published")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(publishedId))
                .andExpect(jsonPath("$.data.records[0].status").value(2))
                .andExpect(jsonPath("$.data.records[0].auditRemark").doesNotExist());
    }

    @Test
    void studentCannotCreateActivityDraft() throws Exception {
        createUserWithRole("activity_flow_student", "ACTIVITY_FLOW_STU", "STUDENT");
        String studentToken = loginAndReturnToken("activity_flow_student");

        mockMvc.perform(post("/api/activities/drafts")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType("application/json")
                        .content(activityDraftJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void studentCannotEditActivity() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_student", "ACTIVITY_FLOW_STU", "STUDENT");
        Long activityId = saveDraftAndReturnId(loginAndReturnToken("activity_flow_organizer"), "Activity Flow Test Edit");
        String studentToken = loginAndReturnToken("activity_flow_student");

        mockMvc.perform(put("/api/activities/{id}", activityId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType("application/json")
                        .content(activityUpdateJson("Activity Flow Test Edit By Student")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void organizerCannotEditOtherOrganizerActivity() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_organizer2", "ACTIVITY_FLOW_ORG2", "ORGANIZER");
        Long activityId = saveDraftAndReturnId(loginAndReturnToken("activity_flow_organizer"), "Activity Flow Test Owner");
        String otherOrganizerToken = loginAndReturnToken("activity_flow_organizer2");

        mockMvc.perform(put("/api/activities/{id}", activityId)
                        .header("Authorization", "Bearer " + otherOrganizerToken)
                        .contentType("application/json")
                        .content(activityUpdateJson("Activity Flow Test Hijack")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void rejectedActivityCanBeEditedAndSubmittedAgain() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_admin", "ACTIVITY_FLOW_ADMIN", "ADMIN");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");
        String adminToken = loginAndReturnToken("activity_flow_admin");
        Long activityId = saveDraftAndReturnId(organizerToken, "Activity Flow Test Rejected");
        submit(activityId, organizerToken);
        reject(activityId, adminToken, "Need more details");

        mockMvc.perform(put("/api/activities/{id}", activityId)
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType("application/json")
                        .content(activityUpdateJson("Activity Flow Test Rejected Updated")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(7))
                .andExpect(jsonPath("$.data.title").value("Activity Flow Test Rejected Updated"));

        mockMvc.perform(post("/api/activities/{id}/submit", activityId)
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(1));
    }

    @Test
    void rejectWithoutRemarkFailsAndRejectWithRemarkSetsRejectedStatus() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_admin", "ACTIVITY_FLOW_ADMIN", "ADMIN");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");
        String adminToken = loginAndReturnToken("activity_flow_admin");
        Long activityId = saveDraftAndReturnId(organizerToken, "Activity Flow Test Reject");
        submit(activityId, organizerToken);

        mockMvc.perform(post("/api/admin/activities/{id}/audit", activityId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"approved\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/api/admin/activities/{id}/audit", activityId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"approved\":false,\"remark\":\"Need more details\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(7))
                .andExpect(jsonPath("$.data.statusText").value("审核驳回"))
                .andExpect(jsonPath("$.data.auditRemark").value("Need more details"));
    }

    @Test
    void organizerMyActivitiesOnlyReturnsOwnActivities() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        createUserWithRole("activity_flow_organizer2", "ACTIVITY_FLOW_ORG2", "ORGANIZER");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");
        String otherOrganizerToken = loginAndReturnToken("activity_flow_organizer2");
        Long ownActivityId = saveDraftAndReturnId(organizerToken, "Activity Flow Test Mine");
        saveDraftAndReturnId(otherOrganizerToken, "Activity Flow Test Not Mine");

        mockMvc.perform(get("/api/activities/my")
                        .header("Authorization", "Bearer " + organizerToken)
                        .param("status", "0")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(ownActivityId));

        mockMvc.perform(get("/api/activities/my/{id}", ownActivityId)
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.canEdit").value(true))
                .andExpect(jsonPath("$.data.canSubmit").value(true))
                .andExpect(jsonPath("$.data.canAudit").value(false));
    }

    @Test
    void invalidTimeRangeFailsWhenCreatingActivity() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");

        mockMvc.perform(post("/api/activities/drafts")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType("application/json")
                        .content(activityDraftJson("Activity Flow Test Invalid Time",
                                "2030-01-02T09:00:00",
                                "2030-01-01T09:00:00",
                                "2030-01-03T09:00:00",
                                "2030-01-03T11:00:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void organizerCannotApproveActivity() throws Exception {
        createUserWithRole("activity_flow_organizer", "ACTIVITY_FLOW_ORG", "ORGANIZER");
        String organizerToken = loginAndReturnToken("activity_flow_organizer");

        String draftResponse = mockMvc.perform(post("/api/activities/drafts")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType("application/json")
                        .content(activityDraftJson()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long activityId = objectMapper.readTree(draftResponse).path("data").path("id").asLong();

        mockMvc.perform(post("/api/activities/{id}/submit", activityId)
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/activities/{id}/approve", activityId)
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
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

    private Long saveDraftAndReturnId(String token, String title) throws Exception {
        String response = mockMvc.perform(post("/api/activities/drafts")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content(activityDraftJson(title)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void submit(Long activityId, String token) throws Exception {
        mockMvc.perform(post("/api/activities/{id}/submit", activityId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private void approve(Long activityId, String token) throws Exception {
        mockMvc.perform(post("/api/admin/activities/{id}/approve", activityId)
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"auditRemark\":\"approved\"}"))
                .andExpect(status().isOk());
    }

    private void reject(Long activityId, String token, String remark) throws Exception {
        mockMvc.perform(post("/api/admin/activities/{id}/audit", activityId)
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"approved\":false,\"remark\":\"%s\"}".formatted(remark)))
                .andExpect(status().isOk());
    }

    private String activityDraftJson() {
        return activityDraftJson("Activity Flow Test Demo");
    }

    private String activityDraftJson(String title) {
        return activityDraftJson(title,
                "2030-01-01T09:00:00",
                "2030-01-02T09:00:00",
                "2030-01-03T09:00:00",
                "2030-01-03T11:00:00");
    }

    private String activityDraftJson(
            String title,
            String registrationStartTime,
            String registrationEndTime,
            String activityStartTime,
            String activityEndTime
    ) {
        Long categoryId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM activity_category
                WHERE status = 1
                ORDER BY sort_order ASC, id ASC
                LIMIT 1
                """, Long.class);
        return """
                {
                  "title": "%s",
                  "summary": "Flow test summary",
                  "content": "Public activity detail content.",
                  "coverImage": "https://example.com/cover.png",
                  "categoryId": %d,
                  "organizerName": "Flow Test Organizer",
                  "location": "Campus Hall",
                  "registrationStartTime": "%s",
                  "registrationEndTime": "%s",
                  "activityStartTime": "%s",
                  "activityEndTime": "%s",
                  "maxParticipants": 100
                }
                """.formatted(title, categoryId, registrationStartTime, registrationEndTime, activityStartTime, activityEndTime);
    }

    private String activityUpdateJson(String title) {
        return activityDraftJson(title);
    }

    private Long firstCategoryId() {
        return jdbcTemplate.queryForObject("""
                SELECT id
                FROM activity_category
                WHERE status = 1
                ORDER BY sort_order ASC, id ASC
                LIMIT 1
                """, Long.class);
    }
}
