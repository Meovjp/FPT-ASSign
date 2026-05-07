package com.devteria.profile.configuration;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.service.RedisRateLimitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final RedisRateLimitService redisRateLimitService;
    private final ObjectMapper objectMapper;

    @Value("${server.servlet.context-path:/profile}")
    private String contextPath;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !("POST".equalsIgnoreCase(request.getMethod())
                && (uri.equals(contextPath + "/auth/login") || uri.endsWith("/auth/login")));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String clientKey = resolveClientKey(request);
        RedisRateLimitService.RateLimitDecision decision = redisRateLimitService.checkLoginAttempt(clientKey);

        response.setHeader("X-RateLimit-Limit", String.valueOf(redisRateLimitService.getMaxAttempts()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(decision.retryAfterSeconds()));

        if (!decision.allowed()) {
            response.setStatus(HttpServletResponse.SC_REQUEST_TIMEOUT);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);

            objectMapper.writeValue(
                    response.getWriter(),
                    ApiResponse.builder()
                            .code(ErrorCode.RATE_LIMIT_EXCEEDED.getCode())
                            .message(ErrorCode.RATE_LIMIT_EXCEEDED.getMessage())
                            .build()
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        return request.getRemoteAddr();
    }
}