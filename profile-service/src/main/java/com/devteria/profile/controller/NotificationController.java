package com.devteria.profile.controller;

import java.util.List;
import java.util.UUID;

import com.devteria.profile.dto.ApiResponse;
import com.devteria.profile.notification.dto.NotificationResponse;
import com.devteria.profile.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/me")
    public ApiResponse<List<NotificationResponse>> myNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "20") int limit) {
        String username = jwt.getClaimAsString("preferred_username");
        return ApiResponse.<List<NotificationResponse>>builder()
                .result(notificationService.getMyNotifications(username, limit))
                .build();
    }

    @GetMapping("/me/unread-count")
    public ApiResponse<Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return ApiResponse.<Long>builder()
                .result(notificationService.getUnreadCount(username))
                .build();
    }

    @PostMapping("/{notificationId}/read")
    public ApiResponse<String> markAsRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notificationId) {
        String username = jwt.getClaimAsString("preferred_username");
        notificationService.markAsRead(notificationId, username);
        return ApiResponse.<String>builder()
                .message("Notification marked as read")
                .build();
    }

    @PostMapping("/read-all")
    public ApiResponse<String> markAllAsRead(@AuthenticationPrincipal Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        notificationService.markAllAsRead(username);
        return ApiResponse.<String>builder()
                .message("All notifications marked as read")
                .build();
    }
}