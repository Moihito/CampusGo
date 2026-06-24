package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.common.ResultCode;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public ApiResponse<String> health() {
        return ApiResponse.success("CampusGo server is running");
    }

    @GetMapping("/health/database")
    public ApiResponse<String> databaseHealth() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (Integer.valueOf(1).equals(result)) {
                return ApiResponse.success("Database connection is healthy");
            }
            return new ApiResponse<>(ResultCode.INTERNAL_ERROR.getCode(), "database check failed", "Unexpected database response");
        } catch (DataAccessException ex) {
            return new ApiResponse<>(ResultCode.INTERNAL_ERROR.getCode(), "database connection failed", sanitizeError(ex));
        }
    }

    private String sanitizeError(DataAccessException ex) {
        String message = ex.getMostSpecificCause() == null
                ? ex.getMessage()
                : ex.getMostSpecificCause().getMessage();
        if (message == null || message.isBlank()) {
            message = ex.getClass().getSimpleName();
        }
        return message
                .replaceAll("(?i)(password=)[^&\\s]+", "$1******")
                .replaceAll("(?i)(pwd=)[^&\\s]+", "$1******");
    }
}
