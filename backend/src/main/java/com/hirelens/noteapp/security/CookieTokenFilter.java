package com.hirelens.noteapp.security;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.http.HttpHeaders;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Presenta el JWT de la cookie como header {@code Authorization} para que lo procese el resource server.
 *
 * <p>Debe ir <b>después de CsrfFilter</b>. Spring Security omite CSRF en las peticiones que ya traen un bearer
 * token; si la cookie se tradujera antes (o con un BearerTokenResolver propio), las peticiones autenticadas
 * por cookie quedarían sin protección CSRF.
 *
 * <p>No es un bean, para que Spring Boot no lo registre además como filtro de servlet.
 */
public class CookieTokenFilter extends OncePerRequestFilter {

    private final String cookieName;
    private final RequestMatcher ignoredRequests;

    /**
     * @param ignoredRequests rutas que no deben leer la cookie: un token inválido se rechaza con 401 incluso en
     *                        rutas públicas, e impediría volver a iniciar sesión
     */
    public CookieTokenFilter(String cookieName, RequestMatcher ignoredRequests) {
        this.cookieName = cookieName;
        this.ignoredRequests = ignoredRequests;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getHeader(HttpHeaders.AUTHORIZATION) != null || ignoredRequests.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Cookie cookie = WebUtils.getCookie(request, cookieName);
        boolean hasToken = cookie != null && StringUtils.hasText(cookie.getValue());
        chain.doFilter(hasToken ? new BearerRequest(request, cookie.getValue()) : request, response);
    }

    private static final class BearerRequest extends HttpServletRequestWrapper {

        private final String authorization;

        BearerRequest(HttpServletRequest request, String token) {
            super(request);
            this.authorization = "Bearer " + token;
        }

        @Override
        public String getHeader(String name) {
            return HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name) ? authorization : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)
                    ? Collections.enumeration(Set.of(authorization))
                    : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
            names.add(HttpHeaders.AUTHORIZATION);
            return Collections.enumeration(names);
        }
    }
}
