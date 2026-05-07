package com.devteria.profile.configuration;

import java.io.IOException;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class InternalApiSecurityFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.internal-secret}")
    private String internalSecret;

    @PostConstruct
    void validateConfig() {
        if (internalSecret == null || internalSecret.isBlank()) {
            throw new IllegalStateException("APP_INTERNAL_SECRET is required");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (path.startsWith("/profile/internal/auth/")) {
            String headerSecret = request.getHeader("X-Internal-Secret");

            if (headerSecret == null || !headerSecret.equals(internalSecret)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(
                        response.getWriter(),
                        ApiResponse.builder()
                                .code(ErrorCode.INVALID_INTERNAL_SECRET.getCode())
                                .message(ErrorCode.INVALID_INTERNAL_SECRET.getMessage())
                                .build());
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
