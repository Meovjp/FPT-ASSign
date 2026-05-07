package com.devteria.profile.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.devteria.profile.dto.request.ValidatePasswordRequest;
import com.devteria.profile.dto.response.InternalUserResponse;
import com.devteria.profile.dto.response.InternalValidationResponse;
import com.devteria.profile.entity.User;
import com.devteria.profile.exception.InternalUserNotFoundException;
import com.devteria.profile.repository.UserRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InternalAuthService {

    UserRepository userRepository;
    PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public InternalUserResponse findUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new InternalUserNotFoundException("User not found"));
        return toInternalUserResponse(user);
    }

    @Transactional(readOnly = true)
    public InternalUserResponse findUserById(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new InternalUserNotFoundException("User not found"));
        return toInternalUserResponse(user);
    }

    @Transactional(readOnly = true)
    public InternalUserResponse findUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InternalUserNotFoundException("User not found"));
        return toInternalUserResponse(user);
    }

    public InternalValidationResponse validatePassword(ValidatePasswordRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new InternalUserNotFoundException("User not found"));

        return InternalValidationResponse.builder()
                .valid(passwordEncoder.matches(request.getPassword(), user.getPassword()))
                .build();
    }

    public void updatePassword(ValidatePasswordRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new InternalUserNotFoundException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
    }

    private InternalUserResponse toInternalUserResponse(User user) {
        return InternalUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .accountNonLocked(user.isAccountNonLocked())
                .credentialsNonExpired(user.isCredentialsNonExpired())
                .roles(user.getRoles())
                .build();
    }
}

