package com.devteria.profile.service;

import java.util.List;

import jakarta.transaction.Transactional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import com.devteria.profile.dto.request.RegistrationRequest;
import com.devteria.profile.dto.response.ProfileResponse;
import com.devteria.profile.mapper.ProfileMapper;
import com.devteria.profile.repository.ProfileRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileService {
    ProfileRepository profileRepository;
    ProfileMapper profileMapper;

    public List<ProfileResponse> getAllProfiles() {
        var profiles = profileRepository.findAll();
        return profiles.stream().map(profileMapper::toProfileResponse).toList();
    }

    @Transactional
    @CacheEvict(cacheNames = "report:profile-rows", allEntries = true)
    public ProfileResponse register(RegistrationRequest request, String userId) {
        var profile = profileMapper.toProfile(request);
        profile.setUserId(userId);
        profile = profileRepository.save(profile);
        return profileMapper.toProfileResponse(profile);
    }
}
