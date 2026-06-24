package com.campusgo.security;

import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@Component
@ConfigurationProperties(prefix = "checkin")
public class CheckInProperties {

    @Min(value = 0, message = "checkin.early-minutes 不能小于0")
    private Long earlyMinutes;

    @Min(value = 0, message = "checkin.late-minutes 不能小于0")
    private Long lateMinutes;
}
