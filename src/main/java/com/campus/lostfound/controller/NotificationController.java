package com.campus.lostfound.controller;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.NotificationService;
import com.campus.lostfound.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @GetMapping("/notifications")
    public String notificationsPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getById(principal.getId());
        model.addAttribute("notifications", notificationService.getUserNotifications(user));
        return "notifications/list";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id,
                           @RequestParam(required = false) String redirectUrl,
                           @AuthenticationPrincipal CustomUserDetails principal) {
        User user = userService.getById(principal.getId());
        notificationService.markAsRead(id, user);
        if (redirectUrl != null && redirectUrl.startsWith("/")) {
            return "redirect:" + redirectUrl;
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/mark-all-read")
    public String markAllRead(@AuthenticationPrincipal CustomUserDetails principal,
                              RedirectAttributes redirectAttributes) {
        User user = userService.getById(principal.getId());
        int updated = notificationService.markAllAsRead(user);
        redirectAttributes.addFlashAttribute("successMessage", updated + " notification(s) marked as read.");
        return "redirect:/notifications";
    }

    @GetMapping("/api/notifications/unread-count")
    @ResponseBody
    public Map<String, Long> unreadCountApi(@AuthenticationPrincipal CustomUserDetails principal) {
        User user = userService.getById(principal.getId());
        return Map.of("unreadCount", notificationService.getUnreadCount(user));
    }
}
