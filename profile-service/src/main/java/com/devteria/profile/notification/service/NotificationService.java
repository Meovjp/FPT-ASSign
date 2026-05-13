package com.devteria.profile.notification.service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import com.devteria.profile.entity.Notification;
import com.devteria.profile.entity.User;
import com.devteria.profile.notification.dto.NotificationPushPayload;
import com.devteria.profile.notification.dto.NotificationResponse;
import com.devteria.profile.notification.dto.WorkflowNotificationEvent;
import com.devteria.profile.repository.NotificationRepository;
import com.devteria.profile.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

public void handleEvent(WorkflowNotificationEvent event) {
    Set<String> recipients = resolveRecipients(event);
    if (recipients.isEmpty()) {
        return;
    }

    // 1. Gom tất cả Notification vào một List
    List<Notification> notificationsToSave = recipients.stream().map(recipient ->
            Notification.builder()
                    .recipientUsername(recipient)
                    .actorUsername(event.getActorUsername())
                    .eventType(event.getEventType())
                    .title(event.getTitle())
                    .content(event.getContent())
                    .processInstanceId(event.getProcessInstanceId())
                    .taskId(event.getTaskId())
                    .readStatus(false)
                    .build()
    ).toList();

    // 2. Batch Insert: Chỉ 1 lần I/O với cơ sở dữ liệu
    List<Notification> savedNotifications = notificationRepository.saveAll(notificationsToSave);

    // 3. Đẩy WebSocket (nên tạo một ThreadPool và gắn @Async cho hàm pushRealtime)
    for (Notification saved : savedNotifications) {
        pushRealtime(saved.getRecipientUsername(), saved);
    }
}

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String username, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return notificationRepository.findTop20ByRecipientUsernameOrderByCreatedAtDesc(username)
                .stream()
                .limit(safeLimit)
                .map(this::toResponse)
                .toList();
    }



    @Transactional(readOnly = true)
    public long getUnreadCount(String username) {
        return notificationRepository.countByRecipientUsernameAndReadStatusFalse(username);
    }

    @Transactional
    public void markAsRead(UUID notificationId, String username) {
        Notification notification = notificationRepository.findByIdAndRecipientUsername(notificationId, username)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        notification.setReadStatus(true);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(String username) {
        List<Notification> unread = notificationRepository.findByRecipientUsernameAndReadStatusFalseOrderByCreatedAtDesc(username);
        for (Notification n : unread) {
            n.setReadStatus(true);
            n.setReadAt(LocalDateTime.now());
        }
        notificationRepository.saveAll(unread);
    }



    private Set<String> resolveRecipients(WorkflowNotificationEvent event) {
        Set<String> recipients = new LinkedHashSet<>();

        if (event.getRecipientUsernames() != null) {
            recipients.addAll(event.getRecipientUsernames()
                    .stream()
                    .filter(s -> s != null && !s.isBlank())
                    .collect(Collectors.toSet()));
        }

        if (event.getRecipientRole() != null && !event.getRecipientRole().isBlank()) {
            recipients.addAll(userRepository.findUsernamesByRole(event.getRecipientRole()));
        }

        return recipients;
    }

    private void pushRealtime(String recipientUsername, Notification notification) {
        NotificationResponse response = toResponse(notification);
        long unreadCount = notificationRepository.countByRecipientUsernameAndReadStatusFalse(recipientUsername);

        NotificationPushPayload payload = NotificationPushPayload.builder()
                .notification(response)
                .unreadCount(unreadCount)
                .build();

        messagingTemplate.convertAndSendToUser(recipientUsername, "/queue/notifications", payload);
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .eventType(n.getEventType())
                .recipientUsername(n.getRecipientUsername())
                .actorUsername(n.getActorUsername())
                .title(n.getTitle())
                .content(n.getContent())
                .processInstanceId(n.getProcessInstanceId())
                .taskId(n.getTaskId())
                .readStatus(n.isReadStatus())
                .createdAt(n.getCreatedAt())
                .readAt(n.getReadAt())
                .build();
    }

    public void sendForceLogoutSignal(String username) {
        // Gửi một thông điệp đặc biệt xuống topic riêng của user
        messagingTemplate.convertAndSendToUser(
                username,
                "/queue/system-events",
                Map.of("type", "FORCE_LOGOUT", "message", "Your account roles have been updated by Admin. Please login again.")
        );
    }
}