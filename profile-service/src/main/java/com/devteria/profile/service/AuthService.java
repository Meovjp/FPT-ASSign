package com.devteria.profile.service;

import jakarta.transaction.Transactional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.devteria.profile.dto.request.ChangePasswordRequest;
import com.devteria.profile.dto.request.LoginRequest;
import com.devteria.profile.dto.request.RegistrationRequest;
import com.devteria.profile.dto.response.AuthResponse;
import com.devteria.profile.dto.response.KeycloakTokenResponse;
import com.devteria.profile.dto.response.ProfileResponse;
import com.devteria.profile.entity.User;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.repository.KeycloakTokenClient;
import com.devteria.profile.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import java.util.HashSet;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final ProfileService profileService;
    private final PasswordEncoder passwordEncoder;
    private final KeycloakTokenClient keycloakTokenClient;
    private static final String DEFAULT_ROLE = "ROLE_BORROWER";

    @Transactional
    @CacheEvict(cacheNames = "report:user-rows", allEntries = true)
    public ProfileResponse register(RegistrationRequest request) {
        userRepository.findByUsername(request.getUsername()).ifPresent(u -> {
            throw new AppException(ErrorCode.USERNAME_EXISTED);
        });

        userRepository.findByEmail(request.getEmail()).ifPresent(u -> {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        });



        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .enabled(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .emailVerified(true)
                .roles(new HashSet<>()) // Khởi tạo set rỗng
                .build();


        //  Gán Role mặc định cho Borrower
        // Tiền tố "ROLE_" là chuẩn để Spring Security và Keycloak hiểu nhau
        user.getRoles().add(DEFAULT_ROLE);
        user = userRepository.save(user);


        return profileService.register(request, user.getId());
    }

    public AuthResponse login(LoginRequest request) {
        KeycloakTokenResponse token = keycloakTokenClient.login(request.getUsername(), request.getPassword());

        return AuthResponse.builder()
                .accessToken(token.getAccessToken())
                .refreshToken(token.getRefreshToken())
                .username(request.getUsername())
                .build();
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = userRepository
                .findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new RuntimeException("Old password incorrect");
        }

        if (request.getNewPassword().length() < 6) {
            throw new RuntimeException("Password too weak");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}
