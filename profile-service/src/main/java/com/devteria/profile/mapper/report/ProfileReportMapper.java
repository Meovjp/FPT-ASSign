package com.devteria.profile.mapper.report;

import java.util.List;

import org.springframework.stereotype.Component;

import com.devteria.profile.dto.report.ProfileReportDTO;
import com.devteria.profile.entity.Profile;

@Component
public class ProfileReportMapper {

    public ProfileReportDTO toDto(Profile profile) {
        if (profile == null) {
            return null;
        }

        return ProfileReportDTO.builder()
                .profileId(profile.getProfileId())
                .userId(profile.getUserId())
                .firstName(profile.getFirstName())
                .lastName(profile.getLastName())
                .build();
    }

    public List<ProfileReportDTO> toDtoList(List<Profile> profiles) {
        if (profiles == null) {
            return List.of();
        }
        return profiles.stream().map(this::toDto).toList();
    }
}
