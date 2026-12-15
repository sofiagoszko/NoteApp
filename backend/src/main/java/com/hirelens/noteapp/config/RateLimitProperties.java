package com.hirelens.noteapp.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;


/**
 * @param trustProxyHeaders si se usa {@code X-Real-IP} para identificar al cliente. Activar solo cuando el
 *                          backend es accesible únicamente a través del proxy: de lo contrario, cualquiera
 *                          puede falsificar el header y evadir los límites.
 */
@Validated
@ConfigurationProperties(prefix = "app.ratelimit")
public record RateLimitProperties(
        @NotNull @Valid Limit login,
        @NotNull @Valid Limit register,
        @NotNull @Valid Limit global,
        boolean trustProxyHeaders) {

    public record Limit(@Positive long capacity, @NotNull Duration window) {
    }
}
