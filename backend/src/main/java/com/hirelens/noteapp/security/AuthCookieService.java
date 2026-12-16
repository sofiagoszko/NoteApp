package com.hirelens.noteapp.security;

import java.time.Duration;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.hirelens.noteapp.config.AuthCookieProperties;
import com.hirelens.noteapp.config.JwtProperties;

/** Arma la cookie que transporta el JWT. Es HttpOnly: JavaScript no puede leerla. */
@Component
public class AuthCookieService {

    private final AuthCookieProperties cookieProps;
    private final JwtProperties jwtProps;

    public AuthCookieService(AuthCookieProperties cookieProps, JwtProperties jwtProps) {
        this.cookieProps = cookieProps;
        this.jwtProps = jwtProps;
    }

    public ResponseCookie create(String token) {
        return build(token, jwtProps.expiration());
    }

    public ResponseCookie expire() {
        return build("", Duration.ZERO);
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(cookieProps.name(), value)
                .httpOnly(true)
                .secure(cookieProps.secure())
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build();
    }
}
