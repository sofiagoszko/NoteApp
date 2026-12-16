package com.hirelens.noteapp.security;

import java.io.IOException;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.hirelens.noteapp.config.RateLimitProperties;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_TRACKED_CLIENTS = 100_000;

    /** Regla de límite para una ruta. Se usa el matcher de Spring Security porque decodifica la URI. */
    private record Rule(String name, RequestMatcher matcher, RateLimitProperties.Limit limit) {
    }

    private final ClientIpResolver ipResolver;
    private final ErrorResponseWriter errorWriter;
    private final List<Rule> rules;
    private final Cache<String, Bucket> buckets;

    public RateLimitFilter(ClientIpResolver ipResolver, ErrorResponseWriter errorWriter, RateLimitProperties props) {
        this.ipResolver = ipResolver;
        this.errorWriter = errorWriter;

        PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
        this.rules = List.of(
                new Rule("login", paths.matcher(HttpMethod.POST, "/api/users/login"), props.login()),
                new Rule("register", paths.matcher(HttpMethod.POST, "/api/users/register"), props.register()),
                new Rule("global", AnyRequestMatcher.INSTANCE, props.global()));

        // Si un bucket expirara antes que su ventana, esperar inactivo devolvería todos los intentos.
        Duration longestWindow = rules.stream().map(rule -> rule.limit().window())
                .max(Comparator.naturalOrder()).orElseThrow();
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(longestWindow)
                .maximumSize(MAX_TRACKED_CLIENTS)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        Rule rule = rules.stream().filter(r -> r.matcher().matches(request)).findFirst().orElseThrow();
        String key = rule.name() + ":" + ipResolver.resolve(request);

        Bucket bucket = buckets.get(key, k -> newBucket(rule.limit()));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            chain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        errorWriter.write(response, HttpStatus.TOO_MANY_REQUESTS, "Demasiadas solicitudes, intente más tarde");
    }

    private static Bucket newBucket(RateLimitProperties.Limit limit) {
        Bandwidth bandwidth = Bandwidth.builder()
                .capacity(limit.capacity())
                .refillGreedy(limit.capacity(), limit.window())
                .build();
        return Bucket.builder().addLimit(bandwidth).build();
    }
}
