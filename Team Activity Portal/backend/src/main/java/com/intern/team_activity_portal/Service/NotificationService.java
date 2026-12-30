package com.intern.team_activity_portal.Service;

import com.intern.team_activity_portal.Dto.NotificationDto;
import com.intern.team_activity_portal.Entity.Notification;
import com.intern.team_activity_portal.Entity.Squad;
import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.NotificationType;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Exception.ResourceNotFoundException;
import com.intern.team_activity_portal.Mapper.NotificationMapper;
import com.intern.team_activity_portal.Repositories.NotificationRepository;
import com.intern.team_activity_portal.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserRepository userRepository;

    public void sendNotification(User recipient, NotificationType type, String message, Long referenceId) {
        if (recipient == null) {
            return;
        }

        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setMessage(message);
        notification.setReferenceId(referenceId);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        Notification saved = notificationRepository.save(notification);
        NotificationDto dto = notificationMapper.toDto(saved);

        try {

            messagingTemplate.convertAndSend("/topic/notifications-" + recipient.getId(), dto);
            messagingTemplate.convertAndSend("/queue/notifications-" + recipient.getId(), dto);
        } catch (Exception e) {
            log.error("Failed to send WebSocket notification to user {}: {}", recipient.getId(), e.getMessage());
        }
    }

    public void notifyUsers(List<User> recipients, NotificationType type, String message, Long referenceId, Long excludeUserId) {
        if (recipients == null || recipients.isEmpty()) {
            return;
        }
        for (User user : recipients) {
            if (excludeUserId != null && user.getId().equals(excludeUserId)) {
                continue;
            }
            sendNotification(user, type, message, referenceId);
        }
    }

    public void notifyLeadership(NotificationType type, String message, Long referenceId, Long excludeUserId) {
        List<User> leaders = userRepository.findByRoleInAndStateTrue(List.of(Role.SUPER_ADMIN, Role.TEAM_LEADER));
        notifyUsers(leaders, type, message, referenceId, excludeUserId);
    }

    public void notifyChapterLead(Squad squad, NotificationType type, String message, Long referenceId, Long excludeUserId) {
        if (squad != null && squad.getChapterLead() != null) {
            User cl = squad.getChapterLead();
            if (excludeUserId == null || !cl.getId().equals(excludeUserId)) {
                sendNotification(cl, type, message, referenceId);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getUserNotifications(Long userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(notificationMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndIsReadFalse(userId);
    }

    public void markAsRead(Long notificationId, Long currentUserId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

        if (!notification.getRecipient().getId().equals(currentUserId)) {
            throw new AccessDeniedException("You are not authorized to modify this notification");
        }

        notification.setRead(true);
        notificationRepository.save(notification);
    }

    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsReadByRecipientId(userId);
    }
}
