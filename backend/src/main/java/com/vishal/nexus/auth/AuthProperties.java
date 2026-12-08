package com.vishal.nexus.auth;

import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated @ConfigurationProperties(prefix = "nexus.auth")
public record AuthProperties(@NotBlank String appOrigin, @NotBlank String mailFrom,
    boolean cookieSecure, @Pattern(regexp="Lax|Strict|None") String cookieSameSite,
    @Min(1) int verificationMinutes, @Min(1) int refreshHours, @Min(1) int rememberDays,
    @Min(1) int rateLimitPerMinute) {}
