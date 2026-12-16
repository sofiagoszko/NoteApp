package com.hirelens.noteapp.security;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.hirelens.noteapp.config.RateLimitProperties;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class ClientIpResolver {

    private static final String REAL_IP_HEADER = "X-Real-IP";

    private final boolean trustProxyHeaders;

    public ClientIpResolver(RateLimitProperties props) {
        this.trustProxyHeaders = props.trustProxyHeaders();
    }

    public String resolve(HttpServletRequest request) {
        if (trustProxyHeaders) {
            String realIp = request.getHeader(REAL_IP_HEADER);
            if (StringUtils.hasText(realIp)) {
                return realIp.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
