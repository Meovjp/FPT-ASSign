package com.devteria.profile.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devteria.profile.dto.request.ForgotPasswordRequest;
import com.devteria.profile.dto.request.ResetPasswordRequest;
import com.devteria.profile.dto.request.VerifyResetTokenRequest;
import com.devteria.profile.dto.response.ForgotPasswordResponse;
import com.devteria.profile.dto.response.VerifyResetTokenResponse;
import com.devteria.profile.entity.PasswordResetToken;
import com.devteria.profile.entity.User;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.repository.PasswordResetTokenRepository;
import com.devteria.profile.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final int TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.password-reset.token-ttl-minutes:15}")
    private int tokenTtlMinutes;

    @Value("${app.password-reset.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Transactional
    public ForgotPasswordResponse requestReset(ForgotPasswordRequest request) {
        Optional<User> optionalUser = findUser(request.getIdentifier());

        // Không tiết lộ user có tồn tại hay không
        if (optionalUser.isEmpty()) {
            return ForgotPasswordResponse.builder()
                    .message("If the account exists, a password reset email has been sent.")
                    .build();
        }

        User user = optionalUser.get();
        tokenRepository.deleteByUserId(user.getId());

        String rawToken = generateToken();
        String tokenHash = sha256(rawToken);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .userId(user.getId())
                .tokenHash(tokenHash)
                .expiresAt(LocalDateTime.now().plusMinutes(tokenTtlMinutes))
                .usedAt(null)
                .build();

        tokenRepository.save(resetToken);

        String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
        emailService.sendPasswordResetEmail(user.getEmail(), resetLink);

        return ForgotPasswordResponse.builder()
                .message("If the account exists, a password reset email has been sent.")
                .build();
    }

    @Transactional(readOnly = true)
    public VerifyResetTokenResponse verifyToken(VerifyResetTokenRequest request) {
        PasswordResetToken token = findValidToken(request.getToken());
        return VerifyResetTokenResponse.builder()
                .valid(token != null)
                .message(token != null ? "Token is valid" : "Token is invalid or expired")
                .build();
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = findValidToken(request.getToken());
        if (token == null) {
            throw new AppException(ErrorCode.RESET_TOKEN_INVALID);
        }

        User user = userRepository
                .findById(token.getUserId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        tokenRepository.save(token);
    }

    private Optional<User> findUser(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }

        Optional<User> byUsername = userRepository.findByUsername(identifier);
        if (byUsername.isPresent()) return byUsername;

        return userRepository.findByEmail(identifier);
    }

    private PasswordResetToken findValidToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return null;
        }

        String tokenHash = sha256(rawToken);
        Optional<PasswordResetToken> optionalToken = tokenRepository.findByTokenHash(tokenHash);

        if (optionalToken.isEmpty()) return null;

        PasswordResetToken token = optionalToken.get();
        if (token.getUsedAt() != null) return null;
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) return null;

        return token;
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Unable to hash token", e);
        }
    }
}
