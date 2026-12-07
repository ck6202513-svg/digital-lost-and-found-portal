package com.campus.lostfound.controller;

import com.campus.lostfound.entity.Category;
import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.CategoryService;
import com.campus.lostfound.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalModelAttributes {

    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final CategoryService categoryService;

    public GlobalModelAttributes(UserRepository userRepository,
                                 NotificationService notificationService,
                                 CategoryService categoryService) {
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.categoryService = categoryService;
    }

    @ModelAttribute("currentUser")
    public User currentUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            return userRepository.findById(principal.getId()).orElse(null);
        }
        return null;
    }

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount(Authentication authentication) {
        User user = currentUser(authentication);
        if (user == null) return 0L;
        return notificationService.getUnreadCount(user);
    }

    @ModelAttribute("recentNotifications")
    public List<Notification> recentNotifications(Authentication authentication) {
        User user = currentUser(authentication);
        if (user == null) return List.of();
        return notificationService.getRecentNotifications(user);
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories() {
        return categoryService.getActiveCategories();
    }
}
