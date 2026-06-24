package com.campusgo.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    @NotBlank(message = "JWT_SECRET 不能为空，请通过环境变量或配置文件设置 jwt.secret")
    @Size(min = 32, message = "JWT_SECRET 长度不能小于32个字符")
    private String secret;

    @Positive(message = "jwt.expiration 必须大于0")
    private Long expiration;
}
