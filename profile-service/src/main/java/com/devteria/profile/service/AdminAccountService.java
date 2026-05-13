package com.devteria.profile.service;

import com.devteria.profile.dto.request.AdminAccountRoleUpdateRequest;
import com.devteria.profile.dto.request.AdminAccountSearchRequest;
import com.devteria.profile.dto.response.AdminAccountDetailResponse;
import com.devteria.profile.dto.response.AdminAccountListItemResponse;
import com.devteria.profile.dto.response.AdminAccountPageResponse;
import com.devteria.profile.dto.response.AdminAccountRoleResponse;
import com.devteria.profile.entity.User;
import com.devteria.profile.notification.service.NotificationService;
import com.devteria.profile.repository.KeycloakAdminClient;
import com.devteria.profile.repository.UserRepository;
import com.devteria.profile.role.AccountRoleCatalog;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final UserRepository userRepository;
    private final AdminAccountCacheService cacheService;
    private final KeycloakAdminClient keycloakAdminClient;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public AdminAccountPageResponse getAccounts(AdminAccountSearchRequest request) {
        int page = Math.max(request.getPage(), 0);
        int size = request.getSize() <= 0 ? 10 : request.getSize();
        String sort = request.getSort();
        String keyword = request.getKeyword();

        String cacheKey = cacheService.buildListCacheKey(page, size, sort, keyword);
        return cacheService.getCachedPage(cacheKey)
                .orElseGet(() -> {
                    Page<User> userPage = searchUsers(page, size, sort, keyword);
                    AdminAccountPageResponse response = toPageResponse(userPage, page, size);
                    cacheService.cachePage(cacheKey, response);
                    return response;
                });
    }

    @Transactional(readOnly = true)
    public AdminAccountDetailResponse getDetail(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
        return toDetailResponse(user);
    }

    @Transactional(readOnly = true)
    public AdminAccountRoleResponse getRoles(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

        return AdminAccountRoleResponse.builder()
                .userId(user.getId())
                .roles(copyRoles(user.getRoles()))
                .build();
    }

    @Transactional
    public AdminAccountRoleResponse updateRoles(String userId, AdminAccountRoleUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

        Set<String> normalizedRoles = normalizeAndValidateRoles(request.getRoleNames());
        user.setRoles(normalizedRoles);
        userRepository.saveAndFlush(user);

        keycloakAdminClient.logoutByUsername(user.getUsername());

        // Version bump invalidates all paginated list cache keys.
        cacheService.evictAfterMutation();

// 2. Bắn tín hiệu Real-time bắt Frontend đá user ra ngay lập tức
        notificationService.sendForceLogoutSignal(user.getUsername());

        return AdminAccountRoleResponse.builder()
                .userId(user.getId())
                .roles(copyRoles(user.getRoles()))
                .build();
    }

    private Page<User> searchUsers(int page, int size, String sort, String keyword) {
        Pageable pageable = buildPageable(page, size, sort);

        if (keyword == null || keyword.isBlank()) {
            return userRepository.findAll(pageable);
        }

        return userRepository.searchByKeyword(keyword.trim(), pageable);
    }

    private Pageable buildPageable(int page, int size, String sort) {
        if (sort == null || sort.isBlank()) {
            return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "username"));
        }

        String[] parts = sort.split(",", 2);
        if (parts.length == 2) {
            Sort.Direction direction = Sort.Direction.fromString(parts[1]);
            return PageRequest.of(page, size, Sort.by(direction, parts[0]));
        }

        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "username"));
    }

    private AdminAccountPageResponse toPageResponse(Page<User> page, int currentPage, int size) {
        List<AdminAccountListItemResponse> items = page.getContent().stream()
                .map(this::toListItem)
                .toList();

        return AdminAccountPageResponse.builder()
                .page(currentPage)
                .size(size)
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .items(items)
                .build();
    }

    private AdminAccountListItemResponse toListItem(User user) {
        return AdminAccountListItemResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .roles(copyRoles(user.getRoles()))
                .build();
    }

    private AdminAccountDetailResponse toDetailResponse(User user) {
        return AdminAccountDetailResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .accountNonLocked(user.isAccountNonLocked())
                .credentialsNonExpired(user.isCredentialsNonExpired())
                .roles(copyRoles(user.getRoles()))
                .build();
    }

    private Set<String> normalizeAndValidateRoles(Set<String> inputRoles) {
        if (inputRoles == null || inputRoles.isEmpty()) {
            return Set.of();
        }

        return inputRoles.stream()
                .filter(role -> role != null && !role.isBlank())
                .map(String::trim)
                .map(String::toUpperCase)
                .peek(role -> {
                    if (!AccountRoleCatalog.isAllowed(role)) {
                        throw new IllegalArgumentException("Unsupported role: " + role);
                    }
                })
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<String> copyRoles(Set<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(roles);
    }
}
