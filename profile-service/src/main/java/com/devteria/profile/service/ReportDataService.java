package com.devteria.profile.service;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devteria.profile.dto.report.ProfileReportDTO;
import com.devteria.profile.dto.report.UserReportDTO;
import com.devteria.profile.mapper.report.ProfileReportMapper;
import com.devteria.profile.mapper.report.UserReportMapper;
import com.devteria.profile.repository.ProfileRepository;
import com.devteria.profile.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportDataService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final UserReportMapper userReportMapper;
    private final ProfileReportMapper profileReportMapper;

    @Cacheable(cacheNames = "report:user-rows")
    @Transactional(readOnly = true)
    public List<UserReportDTO> fetchUserRows() {
        return userReportMapper.toDtoList(userRepository.findAll());
    }

    @Cacheable(cacheNames = "report:profile-rows")
    @Transactional(readOnly = true)
    public List<ProfileReportDTO> fetchProfileRows() {
        return profileReportMapper.toDtoList(profileRepository.findAll());
    }
}