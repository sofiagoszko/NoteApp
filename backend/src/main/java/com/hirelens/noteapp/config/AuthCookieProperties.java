package com.hirelens.noteapp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * @param name   nombre de la cookie de sesión. Debe ser distinto en cada ambiente que comparta host: los
 *               navegadores no separan cookies por puerto, y DEV pisaría la sesión de PROD en localhost
 * @param secure enviar la cookie solo por HTTPS (los navegadores exceptúan http://localhost)
 */
@Validated
@ConfigurationProperties(prefix = "app.auth.cookie")
public record AuthCookieProperties(@NotBlank String name, boolean secure) {
}
