package com.devteria.profile.mapper.report;

import java.util.List;

import org.springframework.stereotype.Component;

import com.devteria.profile.dto.report.UserReportDTO;
import com.devteria.profile.entity.User;

@Component
public class UserReportMapper {

    public UserReportDTO toDto(User user) {
        if (user == null) {
            return null;
        }

        return UserReportDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .accountNonLocked(user.isAccountNonLocked())
                .credentialsNonExpired(user.isCredentialsNonExpired())
                .emailVerified(user.isEmailVerified())
                .build();
    }

    public List<UserReportDTO> toDtoList(List<User> users) {
        if (users == null) {
            return List.of();
        }
        return users.stream().map(this::toDto).toList();
    }
}
