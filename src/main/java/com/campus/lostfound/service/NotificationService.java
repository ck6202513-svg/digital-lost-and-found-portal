package com.campus.lostfound.service;

import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.entity.NotificationType;
import com.campus.lostfound.entity.Role;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.exception.ResourceNotFoundException;
import com.campus.lostfound.repository.NotificationRepository;
import com.campus.lostfound.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Notification notifyUser(User user, String title, String message, NotificationType type, String relatedUrl) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setRelatedUrl(relatedUrl);
        notification.setRead(false);
        return notificationRepository.save(notification);
    }

    @Transactional
    public void notifyAllAdmins(String title, String message, NotificationType type, String relatedUrl) {
        List<User> admins = userRepository.findByRole(Role.ROLE_ADMIN);
        for (User admin : admins) {
            notifyUser(admin, title, message, type, relatedUrl);
        }
    }

    @Transactional
    public int broadcastToAllStudents(String title, String message, String relatedUrl) {
        List<User> students = userRepository.findByRole(Role.ROLE_STUDENT);
        int count = 0;
        for (User student : students) {
            if (student.isEnabled()) {
                notifyUser(student, title, message, NotificationType.ADMIN_ALERT, relatedUrl);
                count++;
            }
        }
        return count;
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(User user) {
        return notificationRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Notification> getRecentNotifications(User user) {
        return notificationRepository.findTop8ByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return notificationRepository.countByUserAndReadFalse(user);
    }

    @Transactional
    public void markAsRead(Long notificationId, User user) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification not found for current user");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public int markAllAsRead(User user) {
        return notificationRepository.markAllReadForUser(user);
    }
}
