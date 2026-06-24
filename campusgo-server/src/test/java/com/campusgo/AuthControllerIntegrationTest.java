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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-only-secret-for-campusgo-auth-tests-32chars",
        "jwt.expiration=7200000"
})
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    private static final String TEST_USERNAME = "auth_test_user";

    private static final String TEST_STUDENT_NO = "AUTH_TEST_001";

    private static final String TEST_EMAIL = "auth_test_user@example.com";

    private static final String TEST_PASSWORD = "testPass123";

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
    void cleanTestUser() {
        jdbcTemplate.update("""
                DELETE ur
                FROM sys_user_role ur
                INNER JOIN sys_user u ON u.id = ur.user_id
                WHERE u.username LIKE 'auth_test_%'
                   OR u.student_no LIKE 'AUTH_TEST_%'
                """);
        jdbcTemplate.update("""
                DELETE FROM sys_user
                WHERE username LIKE 'auth_test_%'
                   OR student_no LIKE 'AUTH_TEST_%'
                   OR email LIKE 'auth_test_%@example.com'
                """);
    }

    @Test
    void registerSucceedsStoresEncryptedPasswordAndAssignsStudentRole() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(registerJson(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        String storedPassword = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = ?",
                String.class,
                TEST_USERNAME
        );
        assertThat(storedPassword).isNotEqualTo(TEST_PASSWORD);
        assertThat(passwordEncoder.matches(TEST_PASSWORD, storedPassword)).isTrue();

        Integer roleCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM sys_user u
                INNER JOIN sys_user_role ur ON ur.user_id = u.id
                INNER JOIN sys_role r ON r.id = ur.role_id
                WHERE u.username = ?
                  AND r.role_code = 'STUDENT'
                """, Integer.class, TEST_USERNAME);
        assertThat(roleCount).isEqualTo(1);
    }

    @Test
    void duplicateUsernameRegisterFails() throws Exception {
        registerUser(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL);

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(registerJson(TEST_USERNAME, "AUTH_TEST_002", "auth_test_user2@example.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    void loginSucceedsAndReturnsToken() throws Exception {
        registerUser(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL);

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(loginJson(TEST_USERNAME, TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(7200000))
                .andExpect(jsonPath("$.data.user.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.user.password").doesNotExist());
    }

    @Test
    void loginFailureReturnsUnifiedError() throws Exception {
        registerUser(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL);

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(loginJson(TEST_USERNAME, "wrongPassword")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    void meSucceedsWithValidToken() throws Exception {
        registerUser(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL);
        String token = loginAndReturnToken(TEST_USERNAME, TEST_PASSWORD);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value(TEST_USERNAME))
                .andExpect(jsonPath("$.data.roles[0]").value("STUDENT"));
    }

    @Test
    void meWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("未登录或登录已过期"));
    }

    @Test
    void meWithTamperedTokenReturns401() throws Exception {
        registerUser(TEST_USERNAME, TEST_STUDENT_NO, TEST_EMAIL);
        String token = loginAndReturnToken(TEST_USERNAME, TEST_PASSWORD);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token + "tampered"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("登录凭证无效或已过期"));
    }

    private void registerUser(String username, String studentNo, String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(registerJson(username, studentNo, email)))
                .andExpect(status().isOk());
    }

    private String loginAndReturnToken(String username, String password) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(loginJson(username, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        return root.path("data").path("token").asText();
    }

    private String registerJson(String username, String studentNo, String email) {
        return """
                {
                  "username": "%s",
                  "password": "%s",
                  "realName": "测试用户",
                  "studentNo": "%s",
                  "email": "%s",
                  "phone": "13800138000"
                }
                """.formatted(username, TEST_PASSWORD, studentNo, email);
    }

    private String loginJson(String username, String password) {
        return """
                {
                  "username": "%s",
                  "password": "%s"
                }
                """.formatted(username, password);
    }
}
